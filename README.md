<h1 align="center">🛠️ Toolshop test automation framework</h1>

<p align="center">
UI, API and load tests for <a href="https://github.com/testsmith-io/practice-software-testing">Toolshop</a>,
a demo e-commerce application (Angular front end, Laravel REST API)
</p>

<p align="center">
  <a href="https://github.com/dzmitry-viachaslavau/aqa_java_framework/actions/workflows/ci.yml"><img src="https://github.com/dzmitry-viachaslavau/aqa_java_framework/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <a href="https://dzmitry-viachaslavau.github.io/aqa_java_framework/"><img src="https://img.shields.io/badge/Allure-report-F5A623" alt="Allure report"></a>
  <a href="https://github.com/dzmitry-viachaslavau/aqa_java_framework/actions/workflows/aws.yml"><img src="https://github.com/dzmitry-viachaslavau/aqa_java_framework/actions/workflows/aws.yml/badge.svg?branch=main" alt="AWS infra"></a>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Selenium-4.51-43B02A?logo=selenium&logoColor=white" alt="Selenium 4">
  <img src="https://img.shields.io/badge/JUnit-5.14-25A162?logo=junit5&logoColor=white" alt="JUnit 5">
  <img src="https://img.shields.io/badge/REST%20Assured-6.2-6DB33F" alt="REST Assured 6">
  <img src="https://img.shields.io/badge/Karate-1.5-8A2BE2" alt="Karate 1.5">
  <img src="https://img.shields.io/badge/Gatling-3.16-FF9E2A" alt="Gatling 3">
  <img src="https://img.shields.io/badge/report-Allure-F5A623" alt="Allure">
</p>

<h3 align="center">🧰 Tech stack</h3>

<p align="center">
  <img src="media/logo/java.svg" height="56" alt="Java" title="Java 21">&nbsp;&nbsp;
  <img src="media/logo/selenium.svg" height="56" alt="Selenium" title="Selenium 4">&nbsp;&nbsp;
  <img src="media/logo/junit.svg" height="56" alt="JUnit 5" title="JUnit 5">&nbsp;&nbsp;
  <img src="media/logo/maven.svg" height="56" alt="Maven" title="Maven">&nbsp;&nbsp;
  <img src="media/logo/karate.png" height="56" alt="Karate" title="Karate DSL">&nbsp;&nbsp;
  <img src="media/logo/allure.png" height="56" alt="Allure" title="Allure Report">&nbsp;&nbsp;
  <img src="media/logo/docker.svg" height="56" alt="Docker" title="Docker">&nbsp;&nbsp;
  <img src="media/logo/influxdb.svg" height="56" alt="InfluxDB" title="InfluxDB 2">&nbsp;&nbsp;
  <img src="media/logo/grafana.svg" height="56" alt="Grafana" title="Grafana">&nbsp;&nbsp;
  <img src="media/logo/intellij.svg" height="56" alt="IntelliJ IDEA" title="IntelliJ IDEA">
</p>
<p align="center">
  <img src="media/logo/restassured.png" height="30" alt="REST Assured" title="REST Assured">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" height="30" alt="GitHub Actions" title="GitHub Actions">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Testcontainers-291A3F?style=for-the-badge&logo=testcontainers&logoColor=white" height="30" alt="Testcontainers" title="Testcontainers">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/AWS-232F3E?style=for-the-badge&logo=amazonwebservices&logoColor=white" height="30" alt="AWS" title="AWS Lambda, Step Functions, S3, SQS, CloudWatch">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Terraform-7B42BC?style=for-the-badge&logo=terraform&logoColor=white" height="30" alt="Terraform" title="Terraform">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Kubernetes-326CE5?style=for-the-badge&logo=kubernetes&logoColor=white" height="30" alt="Kubernetes" title="Kubernetes: kind and Amazon EKS">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Helm-0F1689?style=for-the-badge&logo=helm&logoColor=white" height="30" alt="Helm" title="Helm">
</p>

---

## 📌 About the project

One Maven project, one set of models and settings, three kinds of tests (API in REST Assured and
Karate DSL, UI in Selenium, load in Gatling) and a GitHub Actions pipeline that brings up its own copy of
the application in every job and runs on every pull request.

| | |
| --- | --- |
| 🔌 **API** | ~330 test methods (about 550 cases with parameters) in 29 classes across 14 resources: users, products, carts, invoices, payment, reports... |
| 🥋 **Karate** | readable `.feature` regression and contract checks of `/status`, `/users/login`, `/products`, `/brands`, `/categories` next to REST Assured |
| 🖥️ **UI** | 32 end-to-end cases in Chrome: registration, login, profile and password change, product search, sorting, brand and category filters, pagination, product comparison, cart and its rental discount, out-of-stock product, favorites, messages, purchase through the checkout, invoice list and details, contact form |
| 🚀 **Load** | Gatling simulations: a full customer journey with smoke / load / stress profiles, and probes that find where each endpoint degrades |
| 📊 **Metrics** | test results, API response times, Selenium actions and Gatling statistics go to InfluxDB; four Grafana dashboards show pass rate, flaky tests, API latency, UI speed and load results over time |
| ☁️ **AWS** | the API suite as a serverless pipeline: Step Functions, Lambda, S3, SQS, CloudWatch alarms; Terraform, tested in LocalStack on every pull request, deployed with GitHub OIDC |
| ☸️ **Kubernetes** | UI tests in Selenium Grid (Helm, KEDA, a browser pod with video per session): in kind on the CI runner, or on an EKS cluster that lives only for the run |
| ⚙️ **CI** | GitHub Actions on every pull request and by hand, with a choice of scope, suite and environment; isolated stand per job; DB checks on Testcontainers; Allure report on GitHub Pages |

## ✨ Highlights

- **Every CI job has its own application.** The job starts Toolshop with Docker Compose on its runner (or
  in Testcontainers for the DB checks) and seeds a fresh database, so jobs share no data and run in
  parallel without stepping on each other.
- **Tests own their data.** A test creates what it needs through the API and cleans up after itself; UI
  tests get their preconditions (a customer, a product, a placed order) through the API instead of clicking through the UI.
- **Parallel by class.** JUnit 5 runs classes concurrently and methods of one class in order, with a fixed
  thread count tuned per job (4 for API; UI runs in one recorded Chrome container, or 4 at a time in
  Selenium Grid on Kubernetes, a Chrome pod with its own video per session).
- **Flaky tests are visible, not hidden.** Surefire reruns a failed test once and reports a pass on rerun
  as *flaky*; a test that still fails turns the job and the pull request check red, with the names of the
  failed tests in the job summary. CI never retries a whole job.
- **Known bugs are documented, not hidden.** 34 bugs found in Toolshop are kept as skipped tests with the
  bug as the reason (`@KnownBug`), so the pipeline is green only when nothing new broke.
- **A failed UI test explains itself.** The Allure report gets a screenshot, the page source and, in CI,
  the video of that browser session.
- **One contract for every layer.** Request and response DTOs in `api.model` are shared by the API tests,
  the UI test setup and the Gatling simulations: a changed field breaks all of them in one place.
- **Load tests that are checked against the server.** Degradation points of all 8 throttled endpoints were
  predicted from the server code, measured with Gatling and matched with the Laravel log to the request.
- **Fail fast configuration.** Settings come from `-D`, environment variables or `.env`; a required value
  that is missing stops the run with the name of the variable, not with a 401 three steps later.

## 🏗️ Architecture

```mermaid
flowchart LR
  subgraph repo["This repository"]
    direction TB
    cfg["config<br/>Config, DriverFactory"]
    model["api.model<br/>request / response DTOs"]
    clients["api.client<br/>15 REST Assured clients"]
    pages["pages<br/>Page Objects + components"]
    helpers["helpers<br/>test data factories"]
    apiT["API tests<br/>src/test/java/api"]
    uiT["UI tests<br/>src/test/java/ui"]
    perfT["Gatling simulations<br/>src/perf/java"]
    karT["Karate features<br/>src/test/resources/karate"]
  end
  subgraph stand["Toolshop stand (Docker)"]
    ui["Angular UI :4200"]
    api["Laravel API :8091"]
    db[("MariaDB")]
  end
  apiT --> clients --> model
  uiT --> pages
  uiT -- "preconditions" --> clients
  perfT --> model
  apiT & uiT --> helpers --> model
  pages --> cfg
  clients --> cfg
  clients --> api
  pages -- "Chrome" --> ui
  perfT -- "HTTP load" --> api
  karT -- "apiUrl from Config" --> api
  ui --> api --> db
  apiT & uiT & karT --> allure["Allure report"]
  apiT & uiT & karT --> influx[("InfluxDB → Grafana")]
  perfT --> gatling["Gatling HTML report"] --> influx
```

## 🧰 Tech stack in detail

| Area | Tools |
| --- | --- |
| Language, build | Java 21, Maven |
| Test runner | JUnit 5 (tags, parallel execution), Surefire with reruns |
| UI | Selenium 4, Page Object pattern, Awaitility for waits, Selenium video container in CI |
| API | REST Assured 6, Jackson, AssertJ (soft assertions) |
| Database | JDBC (`mysql-connector-j`) against the stand's MariaDB, read-only, no ORM |
| API, BDD-style | Karate DSL 1.5 (`karate-junit5`), JSON schema matching, `allure-karate` |
| Load | Gatling 3 Java DSL, gatling-maven-plugin |
| Reporting | Allure (with history), Gatling HTML report, JUnit XML as GitHub check runs |
| Test metrics | InfluxDB and Grafana (Docker locally, Cloud for CI): pass rate, flaky tests, API latency, UI actions and page loads, load test results |
| CI | GitHub Actions (`workflow_dispatch` inputs, composite actions), Testcontainers, GitHub Pages |
| Cloud test infra | AWS Lambda (Java 21, arm64), Step Functions (JSONata), S3, SQS + DLQ, CloudWatch, SNS; Terraform, LocalStack, GitHub OIDC |
| Kubernetes | Selenium Grid Helm chart with KEDA autoscaling, kind in CI, Amazon EKS (Terraform), Kustomize for the stand |

## 📁 Project structure

```text
src/main/java
├── config/        Config (settings from -D / env / .env), DriverFactory (local, headless or remote Chrome)
├── api/client/    one client per API resource, built on a shared RequestSpecification
├── api/model/     requests/ and responses/ DTOs
├── pages/         Page Objects: home, login, registration, product, comparison, favorites, account, profile, invoices, messages, contact, checkout/ steps, components/
├── db/            DbClient (read-only JDBC + Allure attachments), RowMapper, dao/ with one DAO and row record per table
├── helpers/       factories of valid test data (users, products, invoices, payments...)
└── enums/         payment methods, contact subjects, product sort orders
src/test/java
├── api/           API tests by resource; base/ holds auth tokens and base test classes
├── ui/            UI tests; support/ creates customers, products and orders through the API, attaches failure evidence
├── karate/        KarateApiTest: JUnit 5 runner of the Karate features
├── metrics/       what is sent to InfluxDB: test results (JUnit listener, Karate hook), API latency (REST Assured filter), UI actions (WebDriver listener)
├── stand/         ToolshopStand (MariaDB + API in Testcontainers) and the listener that starts it for -Dtestcontainers=true
└── tags/          @Smoke, @Regression, @Db and @KnownBug meta-annotations
src/test/resources
├── karate/        .feature files (status, auth, products, brands, categories), common/ and schemas/ for contract checks
└── karate-config.js  global Karate config: apiUrl from config.Config
src/perf
├── java/perf/     Gatling simulations (compiled only with -Pperf)
├── java/metrics/  GatlingReportPublisher: statistics of the Gatling report → InfluxDB
└── resources/     users.csv feeder, logback config (failed requests are logged in full)
src/lambda                         TestRunnerHandler: the API tests as a Lambda (-Plambda), assembly of the zip
aws-lambda/                        results-parser Lambda (own Maven project): Allure results → summary.json + CloudWatch
infra/terraform/                   the AWS stack: S3, SQS, Lambdas, Step Functions (statemachine/), CloudWatch, SNS
infra/eks/                         short-lived EKS cluster for Selenium Grid: VPC, nodes, IAM roles, video bucket
infra/bootstrap/                   one-time account setup: state bucket, GitHub OIDC, deploy role, permissions boundary
ci/                                compose overrides of the CI stand (amd64 web image, performance build), kind cluster config
k8s/grid/                          Helm values of Selenium Grid: shared values.yaml + values-kind.yaml (CI) + values-eks.yaml
k8s/base, k8s/overlays/ci          the Toolshop stand in Kubernetes (Kustomize)
.github/workflows/ci.yml           pipeline: compile → test → report → publish
.github/workflows/aws.yml          AWS stack in LocalStack on pull requests
.github/workflows/aws-deploy.yml   AWS stack in a real account, by hand (run / deploy / destroy)
.github/workflows/eks-grid.yml     UI tests in Selenium Grid on EKS, by hand (run / deploy / destroy) + scheduled cleanup
.github/actions/                   composite actions: toolshop-stand, k8s-stand, video-browser, kind-grid, eks-destroy, run-tests
monitoring/                        Grafana: local data source and "Test metrics" dashboard, cloud/ with the Grafana Cloud dashboards
docker-compose.monitoring.yml      InfluxDB 2 + Grafana for test metrics
docker-compose.video.yml           Chrome in Docker with per-session video recording
```

## 🚀 Getting started

**Requirements:** JDK 21, Maven 3.9+, Docker, Chrome (for UI tests),
[Allure CLI](https://allurereport.org/docs/install/) (for the report).

### 1. Start the application under test

A local copy, never the public site:

```bash
git clone --depth 1 https://github.com/testsmith-io/practice-software-testing.git toolshop
cd toolshop
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml exec -T laravel-api \
  php artisan migrate:fresh --seed --force < /dev/null
```

The UI is then on http://localhost:4200, the API on http://localhost:8091.

### 2. Configure the tests

Copy `.env.example` to `.env` and fill it in.

| Variable | Meaning |
| --- | --- |
| `BASE_URL` | UI address, default `http://localhost:4200` |
| `API_URL` | API address, e.g. `http://localhost:8091` |
| `CUSTOMER_EMAIL` / `CUSTOMER_PASSWORD` | customer account for UI and API tests |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | admin account for admin-only endpoints |
| `PERF_USER_PASSWORD` | password of the seeded users used by Gatling |
| `INFLUX_URL` / `INFLUX_TOKEN` / `INFLUX_ORG` / `INFLUX_BUCKET` | optional: InfluxDB that receives test results for Grafana (see **Test metrics in Grafana** below) |
| `INFLUX_PERF_BUCKET` | optional: bucket of the Gatling statistics, default `perf` |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | database of the stand for the `@Db` checks; URL and user default to `jdbc:mysql://localhost:3306/toolshop` and `user`, the password has no default |
| `INFLUX_ADMIN_PASSWORD` | password of the local InfluxDB admin, 8+ characters |

Every value can also be passed as an environment variable or as `-D<name>` (for example `-DapiUrl=...`).

## ▶️ Running the tests

Tests are selected by JUnit 5 tags: `api`, `ui` and `karate` come from the base classes, `smoke` and
`regression` from `@Smoke` / `@Regression` on each test.

| What | Command |
| --- | --- |
| Everything | `mvn clean test` |
| API tests only | `mvn clean test -Dgroups=api` |
| UI tests only | `mvn clean test -Dgroups=ui` |
| Smoke suite | `mvn clean test -Dgroups=smoke` |
| UI smoke | `mvn clean test -Dgroups="ui & smoke"` |
| API regression | `mvn clean test -Dgroups="api & regression"` |
| Karate features only | `mvn clean test -Dgroups=karate` |
| Database checks only | `mvn clean test -Dgroups=db` |
| API tests without the database | `mvn clean test -Dgroups=api -DexcludedGroups=db` |
| One class | `mvn clean test -Dtest=LoginTest` |
| Headless Chrome | `mvn clean test -Dgroups=ui -Dheadless=true` |
| Rerun failed tests once (as in CI) | `mvn clean test -Drerun.count=1` |
| Tests of known Toolshop bugs (skipped by default) | `mvn clean test -Dgroups=known-bug -DknownBugs=true` |
| Load test (profile `perf`) | `mvn -Pperf gatling:test -Dgatling.simulationClass=perf.CheckoutSimulation -Dprofile=load` |

**UI tests in Docker with video.** Chrome can run in a container that records every session:

```bash
docker compose -f docker-compose.video.yml up -d
mvn clean test -Dgroups=ui -DremoteUrl=http://localhost:4444 -DvideoDir=target/videos
```

## 📊 Allure report

Every API, UI and Karate test writes its steps, HTTP requests and responses into `target/allure-results`.
A failed UI test also gets a screenshot, the page source and, with `videoDir` set, the video of its session.

```bash
allure serve target/allure-results                      # build the report and open it in the browser
allure generate target/allure-results --clean -o allure-report   # or build a static report
```

In CI every run publishes its report on GitHub Pages, one site per branch, each with its own trend history:
the report of `main` is at the **[root](https://dzmitry-viachaslavau.github.io/aqa_java_framework/)**, the
report of any other branch at `…/aqa_java_framework/branches/<branch>/` (the link is in the run summary).

### Overview

<p align="center">
  <img src="media/screenshots/allure-overview.png" width="900" alt="Allure report overview">
</p>

### Test with steps

<p align="center">
  <img src="media/screenshots/allure-test.png" width="900" alt="Allure test details with steps">
</p>

## 🥋 Karate API tests

Next to the REST Assured suite there is a small Karate DSL layer: fast, readable `.feature` files for
regression and contract checks, mostly of the public read endpoints, plus one admin write flow.

| Feature | Checks |
| --- | --- |
| `status.feature` | `GET /status` is 200, the body matches `schemas/status.json`, `app_name` is `Toolshop` |
| `brands.feature` | `GET /brands` is a non-empty list, every brand matches `schemas/brand.json`, the seeded brands are there; unknown id → 404; search with a short query matches part of the name |
| `categories.feature` | `GET /categories` is a flat list matching `schemas/category.json`, seeded roots present, every `parent_id` points into the list; `GET /categories/tree` nests children (Pliers under Hand Tools), `by_category_slug` filter; `GET /categories/tree/{id}` → 404 for unknown ids (Scenario Outline) |
| `products.feature` | first page and paging metadata, every product matches `schemas/product.json`; page 2 repeats nothing from page 1; `is_rental` / `eco_friendly` filters, price range, sort by price asc/desc; unknown id → 404 |
| `auth.feature` | customer login gives a bearer token matching `schemas/login.json`; unknown credentials → 401 |
| `brands-crud.feature` | as the admin: create → read → delete → 404; a taken slug → 409. A brand left by a failed step is deleted in `afterScenario` |
| `common/*.feature` | reusable `login` and `delete-brand` called from other features; tagged `@ignore`, so they never run on their own |

- **One configuration.** `karate-config.js` takes the base URL from `config.Config#apiUrl()`, so
  `-DapiUrl`, `API_URL` and `.env` work exactly as for REST Assured.
- **JUnit 5 runner.** `karate.KarateApiTest` runs every feature under `classpath:karate` and fails if any
  scenario failed, listing the errors. It carries the tags `api`, `regression` and `karate`, so the CI job
  `test-api` picks it up; `@smoke` inside a feature is a Karate tag, not a JUnit one.
- **Reports.** `allure-karate` writes every scenario with its steps and HTTP calls into the same Allure
  report as the rest; Karate's own HTML report is in `target/karate-reports`. The runner uses one thread:
  with more, the Allure hook hung the run.

```bash
mvn test -Dgroups=karate                                                      # all features
mvn test -Dgroups=karate -Dkarate.options="classpath:karate/brands.feature"   # one feature
mvn test -Dgroups=karate -Dkarate.options="--tags @smoke"                     # one Karate tag
```

## 🗄️ Database checks

Some API behaviour cannot be seen through the API: the password hash, the role, the failed login
counter are hidden columns, and a `DELETE` returning 204 does not prove the row is gone. For these cases
the tests read the Toolshop database (MariaDB 10.6 of the stand, port 3306) over plain JDBC.

| Test class | Checks |
| --- | --- |
| `api.brands.BrandsDbTest` | a brand created with `POST /brands` is stored with the same name and slug; `DELETE /brands/{id}` removes the row |
| `api.users.UsersDbTest` | registration stores a bcrypt hash (`$2y$...`), not the password, with role `user`, enabled and 0 failed logins; two wrong passwords set `failed_login_attempts` to 2; a correct login resets it to 0 |

- **The API writes, the database is only read.** Test data is created and cleaned up through the API, as
  in the other API tests; `db.DbClient` opens every connection read-only.
- **Small on purpose.** `DbClient` (one connection per query, `PreparedStatement` only), a `RowMapper`
  lambda and one DAO + row record per table (`BrandsDao`/`BrandRow`, `UsersDao`/`UserRow`). No ORM and
  no connection pool: a few checks per run do not need them, and the SQL stays visible in the code.
- **Visible in Allure.** Every query is a step named after its SQL, with the SQL, its parameters and the
  returned rows attached.
- **Next to the API tests.** DB checks live in the package of their API resource and are selected by the
  `db` tag (`@Db`), not by a separate package.

### Without the stand: Testcontainers

The same DB checks can run against a throwaway backend that the test run starts itself, with no
`docker compose up`. Only Docker has to be running:

```bash
mvn test -Dgroups=db -Dtestcontainers=true
```

`stand.ToolshopStand` starts MariaDB 10.6 and the Toolshop API (sprint5) in Docker on a private network;
`stand.TestcontainersStandListener` (a JUnit `LauncherSessionListener`) starts it once per run, before any
test class is loaded, and points `apiUrl` and the DB settings at it. The tests themselves do not change.
The first run pulls the images and takes a few minutes; later runs need about 30 s. `.env` still has to
hold the `ADMIN_*` and `CUSTOMER_*` accounts: the seed is the same as on the stand.

Decisions behind it:

- **MariaDB, not MySQL.** The stand runs MariaDB 10.6, so the container does too: the tests check the
  engine the application really uses, with its types, defaults and collations.
- **API + DB, no UI.** The DB checks create their data through the API, so the database alone is not
  enough. The UI, nginx and cron are left out: the whole environment is the job of the compose stand
  (and of Helm later), Testcontainers covers the fast backend loop.
- **Schema and seed from the application.** The API container runs `migrate:fresh --seed` against the
  empty database, so there is no SQL dump in the repository to drift from the application.
- **One stand per run.** A launcher session listener instead of `@Testcontainers`/`@Container`: those
  start containers per test class, and the parallel classes would each wait for their own backend.

## 🏋️ Load testing

Load tests live in `src/perf` and are switched on by the Maven profile `perf`, so the usual build does
not even have Gatling on the classpath.

```bash
mvn -Pperf gatling:test -Dgatling.simulationClass=perf.CheckoutSimulation -Dprofile=load
```

| Simulation | What it does |
| --- | --- |
| `CheckoutSimulation` | customer journey login → catalogue → cart → invoice; profiles `smoke`, `load`, `stress`; fails if errors > `-DmaxErrorPct` (1%) or p95 of any request > `-Dp95Ms` (800 ms) |
| `ProductsSmokeSimulation` | baseline: browsing products below the degradation threshold |
| `DegradationProbeSimulation` | one endpoint at a constant rate (`-Dpath -Drps -DdurationSec`) to find where it slows down |
| `AuthProbeSimulation` | the same for endpoints behind login (`-Das=admin`) |
| `RegisterProbeSimulation` | registration with a new user in every request |
| `CascadeSimulation` | a login storm growing in steps next to a steady `POST /carts` "victim": shows whether overload of one endpoint spreads to another and how it recovers (`-DvictimRps -DloginStart -DloginStep -Dsteps -DstepSec -DbaselineSec -DrecoverySec`) |

Design choices worth knowing: an open injection model (customers do not wait for each other), think time
between steps, `exitHereIfFailed` after every step the next ones depend on, a p95 assertion **per request**
(`forAll`) so a failure names the slow endpoint, and test data prepared outside the measured load.

The HTML report is written to `target/gatling/<simulation>-<timestamp>/index.html`.
Failed requests are logged with their request, response and session; add `-DhttpLog=TRACE` to log every
request, `-DhttpLog=OFF` to log none.

With InfluxDB configured, the statistics of the newest report can be sent to the **Performance** dashboard
(see below):

```bash
mvn -Pperf exec:java -Dgatling.simulationClass=perf.CheckoutSimulation -Dprofile=load
```

## 📈 Test metrics in Grafana

Allure shows one run in detail; Grafana shows how the suite behaves over weeks: pass rate, test time and
flaky tests, and how fast the API and the UI are. The tests write to InfluxDB, and Grafana reads it from there.

```mermaid
flowchart LR
  tests["mvn test<br/>JUnit listener, Karate hook,<br/>REST Assured filter, WebDriver listener"] -- "bucket tests" --> influx[("InfluxDB")]
  gatling["mvn -Pperf exec:java<br/>Gatling report publisher"] -- "bucket perf" --> influx
  influx --> grafana["Grafana dashboards"]
```

### Dashboards

| Dashboard | What it answers | Where |
| --- | --- | --- |
| [Test metrics](monitoring/grafana/dashboards/test-metrics.json) | pass rate, failed, flaky and slowest tests by suite | local Grafana, provisioned from the repository |
| [API latency](monitoring/grafana/cloud/api-latency.json) | p50 / p95 / p99 of every endpoint, the last run against a baseline of `main`, slowest requests, 5xx | Grafana Cloud |
| [UI tests](monitoring/grafana/cloud/ui-tests.json) | which Page Object methods and pages got slower, browser start time, where UI tests break and with which exception | Grafana Cloud |
| [Performance](monitoring/grafana/cloud/performance.json) | Gatling runs: percentiles, throughput, errors and assertions, the last run against a baseline of `main` | Grafana Cloud |

The baseline is the median of the last runs of `main`, so one slow run does not move it. The dashboards in
`cloud/` query InfluxDB 3 with SQL, so they do not work with the local InfluxDB 2; to import them into another
Grafana, replace the data source `uid` with your own.

### Run it locally

**1.** Add the InfluxDB settings to `.env`:

```properties
INFLUX_URL=http://localhost:8086
INFLUX_TOKEN=<any long random string>
INFLUX_ORG=aqa
INFLUX_BUCKET=tests
INFLUX_ADMIN_PASSWORD=<8+ characters>
```

> ⚠️ **No `$` in `INFLUX_TOKEN`.** Docker Compose treats `$` in `.env` as the start of a variable and cuts
> the token, while the tests read it literally, so every write fails with `401 Unauthorized`.
> Letters and digits are enough, e.g. `openssl rand -hex 32`.

**2.** Start InfluxDB and Grafana, then run the tests as usual:

```bash
docker compose -f docker-compose.monitoring.yml up -d
mvn clean test
```

**3.** Open Grafana on http://localhost:3000 (`admin` / `admin` on the first login), dashboard
**AQA → Test metrics**, with filters by branch and suite. InfluxDB itself is on http://localhost:8086.

<p align="center">
  <img src="media/screenshots/grafana-dashboard.png" width="900" alt="Grafana dashboard Test metrics">
</p>

| Panel | What it shows |
| --- | --- |
| Pass rate, Runs, Tests executed, Flaky tests | summary of the chosen time range |
| Pass rate by suite / Failed tests by suite | first-attempt results over time for api, ui and karate |
| Test time per run | sum of test durations per CI job (larger than wall-clock time with parallel threads) |
| Flaky tests | tests that needed a rerun, with the number of such runs and when it last happened |
| Slowest tests / Recent failures | average and maximum duration; latest failed attempts with their run |

### How it works

- **JUnit listener.** `metrics.InfluxTestListener` is registered through
  `META-INF/services/org.junit.platform.launcher.TestExecutionListener`, so every API and UI test is
  reported without any change to the tests. It is off unless `INFLUX_URL` is set.
- **Karate scenarios.** `metrics.InfluxKarateHook` runs next to `AllureKarate` and reports every scenario
  separately (`suite=karate`, the feature file as the class); the Karate runner test itself is not reported.
- **Flaky tests.** A Surefire rerun goes through the listener again and is written as `attempt=2`. A test with
  a failed and a passed attempt in the same run (`run_id`: the GitHub Actions run id, or `local-<time>`) is flaky.
  The pass rate counts first attempts only, so a rerun does not hide a flaky test.
- **API latency.** `metrics.ApiLatencyFilter` is part of the shared request specification and reports the time of
  each REST Assured request by path template (`/brands/{id}`), so all ids of an endpoint make one series.
- **UI metrics.** `metrics.UiActionListener` (a Selenium `WebDriverListener`) reports clicks, typing and page loads
  with the Page Object method that made them; `metrics.UiMetricsExtension` adds browser start time and failures.
- **Load metrics.** `metrics.GatlingReportPublisher` reads the finished Gatling report, so Grafana and the HTML
  report show the same numbers.
- **Never breaks a run.** Results are sent in one request after the test plan; an unreachable InfluxDB is
  logged as a warning.

**In CI** the metrics go to InfluxDB Cloud. `ci.yml` needs two repository secrets, `INFLUX_URL` and
`INFLUX_TOKEN` (with write access to the buckets `tests` and `perf`); the organization and the bucket are set in the
workflow. `GITHUB_RUN_ID`, `GITHUB_REF_NAME`, `GITHUB_JOB` and `GITHUB_SHA` become the `run_id`, `branch`, `job` and
`sha` tags. Without the secrets, for example in a pull request from a fork, nothing is sent and CI runs as before.

## ⚙️ CI/CD in GitHub Actions

The workflow [`ci.yml`](.github/workflows/ci.yml) runs on every pull request to `main`, after every push to
`main` and by hand. Tests run on GitHub-hosted runners, not on a developer's laptop.

### Run the workflow by hand

1. Open **Actions → CI** in the repository.
2. Press **Run workflow** and choose the branch.
3. Pick the inputs from the drop-downs and press **Run workflow** again.

| Input | Options | Effect |
| --- | --- | --- |
| `scope` | `api + ui`, `api`, `ui`, `perf` | which test jobs run; `perf` runs only the Gatling smoke |
| `suite` | `all`, `smoke`, `regression` | JUnit tag filter |
| `env` | `local`, `public` | own stand in every job, or smoke tests against the public demo site |
| `browser` | `docker`, `kind-grid` | where `test-ui` opens Chrome: one container on the runner, or [Selenium Grid in Kubernetes](#️-selenium-grid-in-kubernetes-kind) |

A pull request or a push has no inputs and runs `api + ui`, `all`, `local`, `docker`.

### Pipeline

```mermaid
flowchart LR
  compile --> test-api & test-db & test-ui & perf-smoke
  test-api & test-db & test-ui --> allure-report --> pages["pages (gh-pages, a folder per branch)"]
```

- `test-api` and `test-ui` each start their own Toolshop stand with Docker Compose on the runner, run with
  their own parallelism and publish JUnit XML (a check run on the pull request) and Allure results.
  `test-ui` runs Chrome in a container and records a video of every session, or, with `browser: kind-grid`,
  in Selenium Grid in a kind cluster (see below).
- `test-db` runs the `@Db` checks on a throwaway stand from Testcontainers (MariaDB + Toolshop API), the
  same way as on a laptop with `-Dtestcontainers=true`; it needs no DB credentials in the secrets.
- `allure-report` merges the results of all jobs and keeps the history of each branch between runs in the
  Actions cache; `pages` pushes the report to the `gh-pages` branch (`main` at the root, other branches in
  `branches/<branch>/`), so reports of different branches never overwrite each other.
- `test-api`, `test-db` and `test-ui` gate the pull request: a test that still fails after one Surefire rerun
  fails the job, and the `run-tests` action lists the failed tests in the job summary. Only `perf-smoke` and
  the jobs against the public site are allowed to fail.
- `perf-smoke` runs one customer through the checkout on the `sprint5-performance` stand with a relaxed
  p95 threshold, uploads the Gatling report as an artifact and sends its statistics to Grafana. It runs only with
  `scope: perf` and guards against a broken scenario and gross regressions; real measurements are made on a
  dedicated machine.
- Secrets live in repository secrets (`DOTENV_FILE`, `DOTENV_PUBLIC_FILE`: the content of a `.env`), never
  in the repository.

### Where to find the results

| Result | Where |
| --- | --- |
| Allure report of `main` | [GitHub Pages](https://dzmitry-viachaslavau.github.io/aqa_java_framework/) |
| Allure report of a branch | `https://dzmitry-viachaslavau.github.io/aqa_java_framework/branches/<branch>/` (link in the run summary) |
| Allure report of any run | run summary → artifact `allure-report` → `index.html` |
| Failed tests | check runs **Test report (test-…)** and the job summary on the run or the pull request |
| Gatling report | run summary → artifact `gatling-report` |

## ☸️ Selenium Grid in Kubernetes (kind)

With `browser: kind-grid` the `test-ui` job runs the UI tests in Selenium Grid inside a
[kind](https://kind.sigs.k8s.io/) cluster on the runner. Nothing runs on a laptop: the cluster lives only
as long as the job.

```mermaid
flowchart LR
  tests["JUnit (4 threads)"] -- "localhost:4444" --> hub["Selenium Hub<br/>(NodePort)"]
  hub --> keda["KEDA ScaledJob"]
  keda --> pod1["Chrome pod<br/>+ video + stand-proxy"] & pod2["Chrome pod<br/>+ video + stand-proxy"]
  pod1 & pod2 -- "localhost:4200 / 8091 → runner" --> stand["Toolshop stand<br/>(Docker Compose)"]
  pod1 & pod2 -- "/videos" --> videos["VIDEO_DIR → Allure"]
```

- The Grid is the official Helm chart `docker-selenium/selenium-grid`, pinned to a chart version, with
  [`k8s/grid/values.yaml`](k8s/grid/values.yaml) (shared by every cluster) and
  [`values-kind.yaml`](k8s/grid/values-kind.yaml) (what is specific to kind in CI). EKS adds its own
  `values-eks.yaml` on top of the same chart (see below).
- **KEDA** starts Chrome pods while sessions wait in the queue (up to 4) and removes them afterwards. In kind a
  pod serves up to 5 sessions before it drains, because starting a pod (~20 s) costs more than most UI tests.
  Every session still gets a fresh browser profile and its own video.
- **The stand stays on the runner.** The UI opens `localhost:4200` and calls the API on `localhost:8091`,
  but `localhost` in a pod is the pod itself. A native sidecar (`stand-proxy`, socat) forwards both ports of
  the pod to the runner, so tests, URLs and the stand are the same as with the Docker browser.
- **Videos:** each pod has its own recorder; its folder is a `hostPath` that kind mounts from the runner's
  `VIDEO_DIR`, where the Allure extension finds the video of a failed test by session id.
- The composite action [`kind-grid`](.github/actions/kind-grid/action.yml) creates the cluster
  ([`ci/kind-config.yaml`](ci/kind-config.yaml) maps the Hub to `localhost:4444`), pre-pulls the node images,
  installs the chart and waits for the Hub. `DriverFactory` needs no change: it already speaks to a remote
  Selenium through `REMOTE_URL`.

## 🚢 Selenium Grid on EKS

[`eks-grid.yml`](.github/workflows/eks-grid.yml) runs the same UI tests in the same Helm chart, but on a real
Amazon EKS cluster that exists only for the run: create, test, destroy. It is started by hand.

```mermaid
flowchart LR
  subgraph runner["GitHub runner"]
    tests["JUnit (4 threads)"]
    videodir["VIDEO_DIR → Allure"]
  end
  subgraph eks["EKS cluster (Terraform, infra/eks)"]
    hub["Selenium Hub"] --> pods["Chrome pods (KEDA)<br/>+ recorder + stand-proxy"]
    pods --> stand["Toolshop stand:<br/>UI, nginx, API, MariaDB, Redis"]
  end
  tests -- "kubectl port-forward" --> hub
  tests -- "kubectl port-forward" --> stand
  pods -- "Pod Identity" --> s3["S3: videos"] --> videodir
```

- **Terraform** ([`infra/eks`](infra/eks)): a VPC with public subnets, the cluster, 3 nodes `m7i-flex.large`,
  a bucket for videos. It has its own state, apart from the serverless stack.
- **The stand runs in the cluster** ([`k8s/base`](k8s/base) with the overlay [`k8s/overlays/ci`](k8s/overlays/ci)):
  pods cannot reach the runner, and the public Toolshop must not get the data the full UI suite creates.
- **Nothing is exposed.** There is no load balancer: the runner reaches the Hub and the API through
  `kubectl port-forward`, authenticated by IAM.
- **No keys in the cluster.** The recorders upload videos to S3 with the role of their service account (EKS Pod
  Identity); the nodes have no access to the bucket.
- **Time:** about 30 minutes, of which the tests took 2 (measured with 13 UI tests): AWS needs 11-13 minutes to
  create the cluster and as much to delete it.
- **Cost:** about 0.30 USD per run (control plane 0.10 USD/h, nodes about 0.10 USD/h each). A forgotten cluster
  would cost about 10 USD a day, so `destroy` is a separate job that also runs after a failure, a timeout or a
  cancel, looks for the cluster by name even if the state lost it, and every 6 hours a scheduled run removes a
  cluster older than 2 hours.

## ☁️ Serverless test infrastructure in AWS

The API suite also runs as a serverless pipeline in AWS. Step Functions runs the tests inside a Lambda, the
results go to S3 and through SQS to a parser Lambda, and the parser publishes the pass rate to CloudWatch,
where alarms watch it. The whole stack is Terraform. It is checked in LocalStack on every pull request that
touches it, and deployed to a real AWS account by hand with GitHub OIDC, with no access keys anywhere.

```mermaid
flowchart LR
  gh["GitHub Actions<br/>aws-deploy.yml"] -- "OIDC → 1-hour role" --> sfn["Step Functions<br/>aqa-test-run"]
  sfn -- "Map: a suite per item" --> runner["Lambda aqa-test-runner<br/>JUnit 5 API tests"]
  runner -- "HTTP" --> toolshop["Toolshop API"]
  runner -- "allure-results" --> s3[("S3<br/>runs/&lt;runId&gt;/")]
  sfn -- "run.json marker, written last" --> s3
  s3 -- "ObjectCreated *run.json" --> sqs["SQS<br/>aqa-test-results"]
  sqs -- "after 3 receives" --> dlq["DLQ"]
  sqs --> parser["Lambda aqa-results-parser"]
  parser -- "summary.json" --> s3
  parser -- "AQA/TestRuns" --> cw["CloudWatch<br/>dashboard + alarms"]
  dlq -.-> cw
  cw -- "alarm" --> sns["SNS<br/>aqa-test-alerts"]
```

### How a run goes

1. **Step Functions** gets `{"runId": "...", "suites": [{"suite": "smoke", "tags": "smoke & !db"}]}` and
   runs every suite in the **test-runner Lambda** in parallel (`Map`, up to 4 at a time). Throttling and
   Lambda service errors are retried; failed tests are not errors, they come back in the output.
2. The runner is the framework itself: `mvn package -Plambda` builds the API tests and their dependencies
   into `target/aqa-tests-lambda.zip`, and `TestRunnerHandler` starts the JUnit Platform on package `api`
   with the tag expression of the suite. Allure results go to `s3://…/runs/<runId>/allure-results/`.
3. After all suites the state machine writes `run.json` (suite, branch, commit). It is written last on
   purpose: its S3 event means "the run is complete", so the parser sees every run exactly once.
4. **S3 → SQS → parser Lambda.** The parser reads the Allure results, counts only the last attempt of each
   test (a Surefire rerun does not count twice), writes `summary.json` next to them and publishes
   `Passed`, `Failed`, `PassRate` and `DurationSeconds` per suite to the CloudWatch namespace `AQA/TestRuns`.
   A message that fails 3 times goes to the dead-letter queue.
5. **CloudWatch** has the dashboard `aqa-test-runs`, an alarm per suite when the pass rate drops below 95%,
   and an alarm on a non-empty DLQ. Alarms go to the SNS topic `aqa-test-alerts` and, if the variable
   `ALERT_EMAIL` is set in the GitHub environment `aws`, by email.
6. A `Choice` state fails the execution if any test failed or was aborted, so the run is red in the console
   and in GitHub Actions.

A green run of the state machine in the AWS console:

<p align="center">
  <img src="media/screenshots/aws-step-functions.png" width="600" alt="Step Functions graph of a green test run">
</p>

The CloudWatch dashboard after the run: pass rate, failed and broken tests, run duration, parser errors and
DLQ depth. Metrics are grouped by hour, and only the API suite runs in AWS, so the `ui` series is empty:

<p align="center">
  <img src="media/screenshots/aws-cloudwatch-dashboard.png" width="900" alt="CloudWatch dashboard aqa-test-runs">
</p>

### Two workflows

| Workflow | When | Where | What it checks |
| --- | --- | --- | --- |
| [`aws.yml`](.github/workflows/aws.yml) | every pull request that touches `infra/`, `aws-lambda/`, `src/lambda/`, `pom.xml` or the workflow itself | LocalStack in the GitHub runner, `tflocal` | `terraform fmt` and `validate`, apply, the S3 → SQS → parser chain on fixed fixtures (exact counts), a full Step Functions run against a Toolshop stand on the same runner |
| [`aws-deploy.yml`](.github/workflows/aws-deploy.yml) | by hand: `run`, `deploy` or `destroy` | a real AWS account, `eu-north-1` | the same Terraform with remote state in S3; the smoke suite runs against the public Toolshop; `run` destroys the stack at the end, even after a failure |

The Terraform code is the same in both: LocalStack differs only by `tflocal` endpoints, `x86_64` Lambdas
(the runner is x86; AWS uses `arm64` Graviton, about 20% cheaper) and local state.

### Security

- **No AWS keys.** The deploy job exchanges its GitHub OIDC token for 1-hour credentials of the role
  `aqa-github-deploy`. The role trusts only jobs of this repository in the GitHub environment `aws`.
- **Least privilege.** The role manages only `aqa-*` resources in one region. Every role it creates must
  carry the permissions boundary `aqa-service-boundary`, so a Lambda role can never do more than the test
  pipeline needs, and the deploy role cannot change itself (explicit deny).
- **Bootstrap apart.** [`infra/bootstrap`](infra/bootstrap/README.md) (state bucket, OIDC provider, deploy
  role, boundary) is applied by hand from a laptop with a short-lived session, not with access keys.
- Test accounts come from the `DOTENV_FILE` secret into a Terraform variable and are masked in the logs.

### Cost

One run stays within the free tier of Lambda, Step Functions, SQS and S3. CloudWatch custom metrics are
billed per hour only while they are published, and `run` removes the whole stack after the test run.

## 🧭 Architecture decisions and trade-offs

Why the framework is built the way it is, and what each choice costs.

| Decision | Why | Trade-off |
| --- | --- | --- |
| **One Maven module** for API, UI, Karate, DB and load tests | one set of DTOs and settings: a changed API field breaks every layer in one place | a bigger build; Gatling and the Lambda package sit behind profiles (`-Pperf`, `-Plambda`) to keep `mvn test` fast |
| **Own Toolshop stand in every CI job** (Docker Compose on the runner) | jobs share no data, run in parallel, and a red test means the code, not another job's leftovers | stand start-up time in every job; the published web image is arm64-only, so CI builds an amd64 one |
| **Testcontainers for DB checks** | the `@Db` tests need a database they may read directly; a throwaway MariaDB + API gives that on a laptop and in CI the same way, with no DB credentials in secrets | the DB job is slower than the API job, and Docker is required locally |
| **Redis cache in the CI stand** instead of the file cache | the file store was the root cause of flaky 500 and 401 responses: a product write flushed the whole cache folder while other requests used it | one more container, and a stand that differs from the default Toolshop setup (it now matches the public site) |
| **GitHub Actions** (moved from GitLab CI) | free runners for a public repository, check runs on pull requests, OIDC to AWS, GitHub Pages for Allure | vendor lock-in to workflow YAML; composite actions keep the duplication down |
| **Failed test = red job**, one Surefire rerun | a pass on rerun is reported as flaky and stays visible in Allure and Grafana; a test that still fails blocks the merge | a real flaky test blocks merges until it is fixed, which is the point |
| **Known bugs as skipped tests** (`@KnownBug`) | 34 Toolshop bugs are documented in the code; the pipeline is green only when nothing *new* broke | skipped tests must be revisited when the application is fixed |
| **Allure on GitHub Pages, a folder per branch** | a report link for every branch without a report server | the `gh-pages` branch grows; history is kept in the Actions cache, which can be evicted |
| **InfluxDB Cloud + Grafana Cloud** for metrics in CI (InfluxDB 2 + Grafana in Docker locally) | GitHub runners need a public endpoint, and free tiers are enough for test metrics | the cloud InfluxDB is version 3 with SQL, so cloud dashboards use SQL and the local one uses Flux |
| **Own Gatling collector** instead of Graphite → Telegraf | Gatling 3.12+ dropped the Graphite writer; percentiles per request are pushed after the simulation | metrics come at the end of a run, not live during it |
| **SQS instead of Kinesis** between S3 and the parser | one event per run, no ordering or replay needed; SQS is free at this volume and has a DLQ out of the box | no stream replay; Kinesis would bill per shard-hour even when idle |
| **`run.json` marker** as the trigger | the parser starts once, when all suites are done, not on each of hundreds of result files | the marker must be written last; Step Functions does that |
| **Tests inside a Lambda** instead of a container on ECS | no cluster to run, pay per run; the same JUnit tests, no rewrite | 15-minute limit and a 53 MB package deployed through S3; long or UI suites do not fit |
| **LocalStack on every pull request**, real AWS by hand | infra changes are tested for free and without credentials; the real account sees only reviewed code | LocalStack differs in details (e.g. how `s3:putObject` stores a body), so the parser handles both; ECR is not in the LocalStack Hobby plan, so the Lambdas are zip packages |
| **Selenium Grid in kind** for CI, the default browser still a Docker container | the Helm chart and values are tested for free on every run and move to EKS unchanged; parallel UI tests with a browser pod and a video per session | the cluster adds ~2 minutes to the job, so with the 13 UI tests it was measured on it was not faster than one container; it pays off as the UI suite grows |
| **Stand outside the cluster, socat sidecar in the browser pod** | the same stand action as every other job, and no change to tests or to the Angular build, which calls the API on `localhost:8091` | one extra container per browser pod; the runner's IP on the kind network is looked up at install time |
| **EKS cluster per run**, the stand inside it | the production-like way to run a Grid, for the price of a coffee per ten runs; no idle cost | creating and deleting the cluster takes longer than the tests, so it is started by hand and kind stays the everyday Grid |
| **Public subnets and `port-forward`** in EKS instead of NAT and a load balancer | cheaper, faster to create, and the Hub is never on the internet | tests go through the Kubernetes API, which is fine for a few sessions, not for hundreds |
| **Terraform state in S3 with a lock file** | no DynamoDB table to pay for and manage (`use_lockfile`, Terraform 1.10+) | the bootstrap stack keeps local state, since it creates the bucket |

## 🐞 Bugs found in Toolshop

Tests that fail because of a bug in the application, not in the test, are marked `@KnownBug("…")`
(Karate: tag `@known-bug`). They are skipped with the bug as the reason, so a red run always means a
new problem, while every known bug stays visible as a skipped test in the JUnit and Allure reports.
`@KnownBug` adds the JUnit tag `known-bug`; run them with `-DknownBugs=true` to see which bugs are fixed:

```bash
mvn clean test -Dgroups=known-bug -DknownBugs=true   # REST Assured tests of known bugs
mvn clean test -Dgroups=karate -DknownBugs=true      # Karate features, @known-bug scenarios included
```

34 bugs found so far:

<details>
<summary>Show the list</summary>

| Bug | Test class |
| --- | --- |
| GET /brands/search?q=&lt;text with * ( &lt; @&gt; returns 500 instead of 200 | `BrandsReadTest` |
| The search result is cached and not refreshed after a brand is deleted | `BrandsReadTest` |
| The stand accepts the request without a token (expected 401) | `BrandsWriteTest`, `CategoriesWriteTest`, `ProductsWriteTest` |
| PATCH with the brand's own slug returns 409 instead of 200 | `BrandsWriteTest` |
| No location discount when lat or lng is exactly 0 (London at lng 0 gets none) | `CartsDiscountTest` |
| POST /carts with non-numeric lat and lng returns 500 instead of 422 | `CartsWriteTest` |
| PUT quantity for a product that is not in the cart returns 200 instead of 404 | `CartsWriteTest` |
| GET /categories/search?q=&lt;text with * ( @&gt; returns 500 instead of 200 | `CategoriesReadTest` |
| The search result is cached and not refreshed after a category is deleted | `CategoriesReadTest` |
| POST /categories with an unknown parent_id returns 500 instead of a 4xx | `CategoriesWriteTest` |
| PATCH with the category's own slug returns 409 instead of 200 | `CategoriesWriteTest` |
| PATCH with parent_id equal to the category's own id returns 200 and corrupts the tree (GET /categories/tree/{id} then returns 500) | `CategoriesWriteTest` |
| GET /favorites/{id} returns the favorite of another user (expected 403 or 404) | `FavoritesTest` |
| DELETE /favorites/{id} of another user's favorite returns 204 (expected 403 or 404) | `FavoritesTest` |
| DELETE /favorites/{unknown id} returns 204 instead of 404 | `FavoritesTest` |
| The PDF and its status of an invoice can be read by any logged-in user (expected 403 or 404) | `InvoicesReadTest` |
| POST /invoices with an unknown cart_id returns 404 but stores an empty invoice | `InvoicesWriteTest` |
| POST /invoices does not validate card, bank and installment details (201 or 500) | `InvoicesWriteTest` |
| PUT /invoices/{id} lets the buyer overwrite total, invoice_number and user_id | `InvoicesWriteTest` |
| PATCH /invoices/{id} does not check the city against the postal code (200) | `InvoicesWriteTest` |
| PUT /invoices/{id}/status works for any logged-in user (expected 403 for a non-admin) | `InvoicesWriteTest` |
| GET /messages/{id} of another user's message returns 200 and [] (expected 403 or 404) | `MessagesReadTest` |
| GET /messages/{unknown id} returns 200 and [] instead of 404 | `MessagesReadTest` |
| POST /messages with a name of more than 60 characters returns 500 (the rule allows 120) | `MessagesWriteTest` |
| POST /messages without name and email and without a token returns 500 (and stores the message) | `MessagesWriteTest` |
| Attach-file for an unknown message id returns 200 instead of 404 | `MessagesWriteTest` |
| Any logged-in user can reply to any message (expected 403 or 404) | `MessagesWriteTest` |
| POST /messages/{unknown id}/reply returns 500 instead of 404 | `MessagesWriteTest` |
| PUT /messages/{id}/status works for any logged-in user (expected 403 for a non-admin) | `MessagesWriteTest` |
| POST /payment/check accepts an unknown or missing payment method with 200 | `PaymentCheckTest` |
| GET /products/{unknown id}/related returns 500 instead of 404 | `ProductsReadTest`, `products.feature` |
| The stand lets a customer change product specs (expected 403) | `ProductSpecsWriteTest` |
| POST /products/{unknown id}/specs returns 500 instead of 404 | `ProductSpecsWriteTest` |
| GET /reports/total-sales-of-years?years=abc returns 500 (TypeError), expected 4xx | `ReportsTest` |

</details>

## 📐 Conventions

- Conventional commits (`feat:`, `fix:`, `test:`, `docs:`...), feature branches, pull requests to `main`.
- Every test is independent and can run alone or in parallel.
- Tests are tagged `api` / `ui` through their base classes and `@Smoke` / `@Regression` per test;
  the Karate runner also has `karate`.
- A test that fails because of a bug in Toolshop gets `@KnownBug("BUG: …")` instead of `@Disabled`, so the
  bug is listed, tagged and can be rechecked with `-DknownBugs=true`.
- No secrets in code, config or git history: `.env` is ignored, `.env.example` lists the keys.
