locals {
  metrics_namespace = "AQA/TestRuns"
  parser_timeout    = 30 # seconds; the SQS visibility timeout is derived from it
  # every metric carries the Suite dimension (api, ui, all ...) from run.json
  suites = ["api", "ui"]
}
