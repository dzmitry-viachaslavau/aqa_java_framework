package config;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Central place for framework settings.
 *
 * <p>Every setting is resolved in this order: JVM system property ({@code -Dkey=value}), then
 * environment variable, then the {@code .env} file in the working directory, then the default
 * value (if the setting has one). Blank values are treated as "not set". This lets CI override
 * anything without touching the code, while local runs can keep secrets in a git-ignored
 * {@code .env}.
 *
 * <p>Settings with a default: base URL, headless mode, window size. Settings without a default
 * (credentials) fail fast with a clear message when missing, so no secrets live in the code.
 */
public final class Config {

  /**
   * Values from the {@code .env} file, keyed by environment variable name; empty if no file.
   */
  private static final Properties DOT_ENV = loadDotEnv();

  private Config() {
  }

  /**
   * Base URL of the UI under test.
   *
   * <p>Property {@code baseUrl}, env {@code BASE_URL}, default {@code http://localhost:4200}.
   *
   * @return UI base URL without a trailing path
   */
  public static String baseUrl() {
    return get("baseUrl", "BASE_URL", "http://localhost:4200");
  }

  /**
   * Base URL of the REST API under test.
   *
   * <p>Property {@code apiUrl}, env {@code API_URL}. No default, so the URL is configured per
   * environment in {@code .env} or in CI.
   *
   * @return API base URL without a trailing path
   * @throws IllegalStateException if the setting is not provided
   */
  public static String apiUrl() {
    return required("apiUrl", "API_URL");
  }

  /**
   * Whether the browser runs without a visible window.
   *
   * <p>Property {@code headless}, env {@code HEADLESS}, default {@code false}. Anything other than
   * {@code "true"} (case-insensitive) is treated as {@code false}.
   *
   * @return {@code true} for headless mode
   */
  public static boolean headless() {
    return Boolean.parseBoolean(get("headless", "HEADLESS", "false"));
  }

  /**
   * Browser window width in pixels.
   *
   * <p>Property {@code windowWidth}, env {@code WINDOW_WIDTH}, default {@code 1920}.
   *
   * @return window width in pixels
   * @throws NumberFormatException if the configured value is not an integer
   */
  public static int windowWidth() {
    return Integer.parseInt(get("windowWidth", "WINDOW_WIDTH", "1920"));
  }

  /**
   * Browser window height in pixels.
   *
   * <p>Property {@code windowHeight}, env {@code WINDOW_HEIGHT}, default {@code 1080}.
   *
   * @return window height in pixels
   * @throws NumberFormatException if the configured value is not an integer
   */
  public static int windowHeight() {
    return Integer.parseInt(get("windowHeight", "WINDOW_HEIGHT", "1080"));
  }

  /**
   * Email of the customer test account.
   *
   * <p>Property {@code customerEmail}, env {@code CUSTOMER_EMAIL}. No default.
   *
   * @return customer email
   * @throws IllegalStateException if the setting is not provided
   */
  public static String customerEmail() {
    return required("customerEmail", "CUSTOMER_EMAIL");
  }

  /**
   * Password of the customer test account.
   *
   * <p>Property {@code customerPassword}, env {@code CUSTOMER_PASSWORD}. No default, so the
   * password never appears in the code or in git.
   *
   * @return customer password
   * @throws IllegalStateException if the setting is not provided
   */
  public static String customerPassword() {
    return required("customerPassword", "CUSTOMER_PASSWORD");
  }

  /**
   * Password of the seeded customer accounts that the load tests log in with
   * ({@code customer@...}, {@code customer2@...}; they share one password).
   *
   * <p>Property {@code perfUserPassword}, env {@code PERF_USER_PASSWORD}. No default, so the
   * password never appears in the code or in git.
   *
   * @return password of the perf users
   * @throws IllegalStateException if the setting is not provided
   */
  public static String perfUserPassword() {
    return required("perfUserPassword", "PERF_USER_PASSWORD");
  }

  /**
   * Email of the admin test account, used to clean up users created by tests.
   *
   * <p>Property {@code adminEmail}, env {@code ADMIN_EMAIL}. No default.
   *
   * @return admin email
   * @throws IllegalStateException if the setting is not provided
   */
  public static String adminEmail() {
    return required("adminEmail", "ADMIN_EMAIL");
  }

  /**
   * Password of the admin test account.
   *
   * <p>Property {@code adminPassword}, env {@code ADMIN_PASSWORD}. No default, so the password
   * never appears in the code or in git.
   *
   * @return admin password
   * @throws IllegalStateException if the setting is not provided
   */
  public static String adminPassword() {
    return required("adminPassword", "ADMIN_PASSWORD");
  }

  /**
   * Reads the {@code .env} file from the working directory (the project root under Maven).
   *
   * <p>The file uses {@code KEY=VALUE} lines; blank lines and lines starting with {@code #} are
   * ignored. A missing file is not an error: values then come from other sources.
   *
   * @return loaded values, or an empty {@link Properties} if the file does not exist
   * @throws UncheckedIOException if the file exists but cannot be read
   */
  private static Properties loadDotEnv() {
    Properties props = new Properties();
    Path file = Path.of(".env");
    if (Files.exists(file)) {
      try (Reader reader = Files.newBufferedReader(file)) {
        props.load(reader);
      } catch (IOException e) {
        throw new UncheckedIOException("Cannot read " + file.toAbsolutePath(), e);
      }
    }
    return props;
  }

  /**
   * Resolves a setting: system property, then environment variable, then {@code .env} file, then
   * the default. Blank values count as "not set".
   *
   * @param propKey      system property name, e.g. {@code baseUrl}
   * @param envKey       environment variable name, also the key in {@code .env}, e.g.
   *                     {@code BASE_URL}
   * @param defaultValue value returned when no source has a non-blank value; may be {@code null}
   * @return the resolved value, or {@code defaultValue}
   */
  private static String get(
      String propKey,
      String envKey,
      String defaultValue) {
    String value = System.getProperty(propKey);
    if (value == null || value.isBlank()) {
      value = System.getenv(envKey);
    }
    if (value == null || value.isBlank()) {
      value = DOT_ENV.getProperty(envKey);
    }
    return (value == null || value.isBlank()) ? defaultValue : value;
  }

  /**
   * Resolves a mandatory setting that has no default.
   *
   * @param propKey system property name
   * @param envKey  environment variable name, also the key in {@code .env}
   * @return the resolved non-blank value
   * @throws IllegalStateException if no source provides the value; the message names the
   *                               property and the variable so the user knows how to fix it
   */
  private static String required(String propKey, String envKey) {
    String value = get(propKey, envKey, null);
    if (value == null) {
      throw new IllegalStateException(
          "Required setting is not set: pass -D" + propKey + "=... or env " + envKey
              + " (or put it in .env)");
    }
    return value;
  }

  /**
   * Whether Chrome starts with container-friendly flags.
   *
   * <p>Property {@code containerMode}, env {@code CONTAINER_MODE}, default {@code false}. Anything
   * other than {@code "true"} (case-insensitive) is treated as {@code false}.
   *
   * @return {@code true} when tests run inside a container (e.g. CI)
   */
  public static boolean containerMode() {
    return Boolean.parseBoolean(get("containerMode", "CONTAINER_MODE", "false"));
  }

  /**
   * URL of a remote Selenium (e.g. the container of {@code docker-compose.video.yml}).
   *
   * <p>Property {@code remoteUrl}, env {@code REMOTE_URL}, no default: when not set, tests start
   * a local Chrome.
   *
   * @return remote Selenium URL, or {@code null} for a local browser
   */
  public static String remoteUrl() {
    return get("remoteUrl", "REMOTE_URL", null);
  }

  /**
   * Folder where the Selenium video container writes session videos (its {@code /videos}
   * volume on the host).
   *
   * <p>Property {@code videoDir}, env {@code VIDEO_DIR}, no default: when not set, videos are
   * not attached to the report.
   *
   * @return video folder, or {@code null}
   */
  public static String videoDir() {
    return get("videoDir", "VIDEO_DIR", null);
  }

  /**
   * Address of the InfluxDB 2 that receives test results for the Grafana dashboards.
   *
   * <p>Property {@code influxUrl}, env {@code INFLUX_URL}, no default: when not set, no metrics
   * are sent and the tests run as before.
   *
   * @return InfluxDB URL, e.g. {@code http://localhost:8086}, or {@code null}
   */
  public static String influxUrl() {
    return get("influxUrl", "INFLUX_URL", null);
  }

  /**
   * API token with write access to {@link #influxBucket()}.
   *
   * <p>Property {@code influxToken}, env {@code INFLUX_TOKEN}, no default.
   *
   * @return InfluxDB token, or {@code null}
   */
  public static String influxToken() {
    return get("influxToken", "INFLUX_TOKEN", null);
  }

  /**
   * InfluxDB organization of the metrics bucket.
   *
   * <p>Property {@code influxOrg}, env {@code INFLUX_ORG}, default {@code aqa} (the organization
   * created by {@code docker-compose.monitoring.yml}).
   *
   * @return organization name
   */
  public static String influxOrg() {
    return get("influxOrg", "INFLUX_ORG", "aqa");
  }

  /**
   * InfluxDB bucket that test results are written to.
   *
   * <p>Property {@code influxBucket}, env {@code INFLUX_BUCKET}, default {@code tests}.
   *
   * @return bucket name
   */
  public static String influxBucket() {
    return get("influxBucket", "INFLUX_BUCKET", "tests");
  }

  /**
   * InfluxDB bucket for load test results (Gatling statistics), separate from {@link #influxBucket()}
   * so that the performance dashboard has its own retention and token.
   *
   * <p>Property {@code influxPerfBucket}, env {@code INFLUX_PERF_BUCKET}, default {@code perf}.
   *
   * @return bucket name
   */
  public static String influxPerfBucket() {
    return get("influxPerfBucket", "INFLUX_PERF_BUCKET", "perf");
  }

  /**
   * JDBC URL of the Toolshop database, used by {@code db.DbClient}.
   *
   * <p>Property {@code dbUrl}, env {@code DB_URL}, default
   * {@code jdbc:mysql://localhost:3306/toolshop} (the MariaDB of the local or CI stand).
   *
   * @return JDBC URL
   */
  public static String dbUrl() {
    return get("dbUrl", "DB_URL", "jdbc:mysql://localhost:3306/toolshop");
  }

  /**
   * Database user.
   *
   * <p>Property {@code dbUser}, env {@code DB_USER}, default {@code user} (the user the stand's
   * MariaDB is created with).
   *
   * @return database user name
   */
  public static String dbUser() {
    return get("dbUser", "DB_USER", "user");
  }

  /**
   * Password of {@link #dbUser()}.
   *
   * <p>Property {@code dbPassword}, env {@code DB_PASSWORD}. No default, so the password never
   * appears in the code or in git.
   *
   * @return database password
   * @throws IllegalStateException if the setting is not provided
   */
  public static String dbPassword() {
    return required("dbPassword", "DB_PASSWORD");
  }

  /**
   * Whether the run starts its own Toolshop API and MariaDB in Docker with Testcontainers instead of
   * using the docker compose stand.
   *
   * <p>Property {@code testcontainers}, env {@code TESTCONTAINERS}, default {@code false}. Anything other
   * than {@code "true"} (case-insensitive) is treated as {@code false}. Read by
   * {@code stand.TestcontainersStandListener}, which then overrides {@link #apiUrl()} and the DB settings.
   *
   * @return {@code true} to run against containers
   */
  public static boolean testcontainers() {
    return Boolean.parseBoolean(get("testcontainers", "TESTCONTAINERS", "false"));
  }
}

