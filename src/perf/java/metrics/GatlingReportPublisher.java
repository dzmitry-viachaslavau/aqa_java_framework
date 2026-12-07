package metrics;

import config.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the statistics table of a Gatling HTML report and sends it to the InfluxDB bucket
 * {@link Config#influxPerfBucket()}, where the Grafana "Performance" dashboard reads it.
 *
 * <p>Why the report and not a listener: Gatling 3.12+ has no Graphite writer and no public hook
 * for every response, and since 3.13 the report keeps its numbers only in {@code index.html}
 * (no {@code stats.json}). The table holds exactly what the report shows, so Grafana and the
 * HTML report never disagree, and the simulations stay unchanged. Columns are found by their
 * header text, not by position. The layout belongs to Gatling 3.16 (pinned in the pom): when an
 * upgrade changes it, the publisher logs a warning and sends nothing.
 *
 * <p>Two measurements, one point per request (plus "All Requests") and one per run:
 *
 * <pre>
 * gatling_request,simulation=CheckoutSimulation,profile=smoke,request=GET\ /products,run_id=...,
 *     branch=main,job=perf-smoke,sha=5cd7147 count=11i,ok=11i,ko=0i,error_pct=0,rps=0.55,
 *     min_ms=25,p50_ms=58,p75_ms=79,p95_ms=134,p99_ms=136,max_ms=136,mean_ms=64,stddev_ms=31
 * gatling_run,simulation=...,profile=...,run_id=... assertions_ok=1i,assertions_ko=1i,passed=false
 * </pre>
 *
 * <p>Run after {@code gatling:test}, in the same Maven call or a separate one:
 * {@code mvn -Pperf exec:java -Dgatling.simulationClass=perf.CheckoutSimulation -Dprofile=smoke}.
 * Without an argument the newest folder in {@code target/gatling} is read. Never fails the
 * build: a missing report or a rejected write is only logged.
 */
public final class GatlingReportPublisher {

  private static final Logger LOG = LoggerFactory.getLogger(GatlingReportPublisher.class);

  /** Header text of a statistics column -> field name in InfluxDB. */
  private static final Map<String, String> FIELDS = Map.ofEntries(
      Map.entry("Total", "count"),
      Map.entry("OK", "ok"),
      Map.entry("KO", "ko"),
      Map.entry("% KO", "error_pct"),
      Map.entry("Cnt/s", "rps"),
      Map.entry("Min", "min_ms"),
      Map.entry("50th pct", "p50_ms"),
      Map.entry("75th pct", "p75_ms"),
      Map.entry("95th pct", "p95_ms"),
      Map.entry("99th pct", "p99_ms"),
      Map.entry("Max", "max_ms"),
      Map.entry("Mean", "mean_ms"),
      Map.entry("Std Dev", "stddev_ms"));

  /** Counters are integers in InfluxDB, everything else is a float: a field keeps one type. */
  private static final List<String> INTEGER_FIELDS = List.of("count", "ok", "ko");

  private static final Pattern HEADER =
      Pattern.compile("<th id=\"col-(\\d+)\"[^>]*><span>(?:<abbr[^>]*>)?([^<]+)<");
  private static final Pattern ROW =
      Pattern.compile("<tr id=\"([^\"]+)\"[^>]*>(.*?)</tr>", Pattern.DOTALL);
  private static final Pattern NAME = Pattern.compile("class=\"ellipsed-name\">([^<]*)<");
  private static final Pattern CELL =
      Pattern.compile("<td class=\"value [^\"]*col-(\\d+)\">([^<]*)</td>");
  private static final Pattern ASSERTION =
      Pattern.compile("<td class=\"error-col-2 value (ok|ko) total\">");

  private GatlingReportPublisher() {
  }

  /**
   * Publishes one Gatling report.
   *
   * @param args optional path to the report folder (the one with {@code index.html})
   * @throws IOException when the report folder cannot be listed or read
   */
  public static void main(String[] args) throws IOException {
    InfluxWriter writer = InfluxWriter.INSTANCE;
    if (!writer.enabled()) {
      LOG.info("INFLUX_URL is not set: Gatling statistics are not published");
      return;
    }
    Path report = args.length > 0 ? Path.of(args[0]) : newestReport(Path.of("target", "gatling"));
    if (report == null || !Files.exists(report.resolve("index.html"))) {
      LOG.warn("No Gatling report found ({}): nothing to publish", report);
      return;
    }
    String html = Files.readString(report.resolve("index.html"));
    List<String> points = toPoints(html, writer.runTags(), System.currentTimeMillis());
    if (points.isEmpty()) {
      LOG.warn("No statistics table in {}: has the Gatling report layout changed?", report);
      return;
    }
    if (writer.write(Config.influxPerfBucket(), points)) {
      LOG.info("Published {} Gatling points from {} to bucket {}",
          points.size(), report, Config.influxPerfBucket());
    }
  }

  /**
   * Turns the report into line protocol points; all points of a run share one timestamp.
   *
   * @param html     content of the report's {@code index.html}
   * @param runTags  {@link InfluxWriter#runTags()}
   * @param time     timestamp of the points, epoch milliseconds
   * @return points, or an empty list when the statistics table is not found
   */
  static List<String> toPoints(String html, String runTags, long time) {
    Map<String, String> columns = new HashMap<>();
    Matcher header = HEADER.matcher(html);
    while (header.find()) {
      String field = FIELDS.get(header.group(2).trim());
      if (field != null) {
        columns.put(header.group(1), field);
      }
    }
    String tags = ",simulation=" + InfluxWriter.tag(simulation())
        + ",profile=" + InfluxWriter.tag(System.getProperty("profile", "default"))
        + runTags;

    List<String> points = new ArrayList<>();
    Matcher row = ROW.matcher(html);
    while (row.find()) {
      Matcher name = NAME.matcher(row.group(2));
      if (!name.find()) {
        continue;
      }
      List<String> values = new ArrayList<>();
      Matcher cell = CELL.matcher(row.group(2));
      while (cell.find()) {
        String field = columns.get(cell.group(1));
        String value = cell.group(2).trim().replace(",", "");
        // "-" = no value, e.g. percentiles of a request that never succeeded
        if (field != null && value.matches("\\d+(\\.\\d+)?")) {
          values.add(field + "=" + value + (INTEGER_FIELDS.contains(field) ? "i" : ""));
        }
      }
      if (!values.isEmpty()) {
        points.add("gatling_request" + tags
            + ",request=" + InfluxWriter.tag(unescape(name.group(1)))
            + " " + String.join(",", values) + " " + time);
      }
    }
    if (points.isEmpty()) {
      return points;
    }

    int ok = 0;
    int ko = 0;
    Matcher assertion = ASSERTION.matcher(html);
    while (assertion.find()) {
      if ("ok".equals(assertion.group(1))) {
        ok++;
      } else {
        ko++;
      }
    }
    points.add("gatling_run" + tags
        + " assertions_ok=" + ok + "i,assertions_ko=" + ko + "i,passed=" + (ko == 0)
        + " " + time);
    return points;
  }

  /** Simple class name from {@code -Dgatling.simulationClass}, e.g. {@code CheckoutSimulation}. */
  private static String simulation() {
    String className = System.getProperty("gatling.simulationClass", "unknown");
    return className.substring(className.lastIndexOf('.') + 1);
  }

  /** Request names are HTML-escaped in the report: {@code GET /products/{id}} stays as is. */
  private static String unescape(String text) {
    return text.trim()
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        .replace("&#39;", "'").replace("&amp;", "&");
  }

  private static Path newestReport(Path root) throws IOException {
    if (!Files.isDirectory(root)) {
      return null;
    }
    try (Stream<Path> dirs = Files.list(root)) {
      return dirs.filter(Files::isDirectory)
          .max(Comparator.comparing(p -> p.toFile().lastModified()))
          .orElse(null);
    }
  }
}
