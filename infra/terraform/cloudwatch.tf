resource "aws_sns_topic" "alerts" {
  name = "${var.name_prefix}-test-alerts"
}

resource "aws_sns_topic_subscription" "email" {
  count     = var.alert_email == "" ? 0 : 1
  topic_arn = aws_sns_topic.alerts.arn
  protocol  = "email" # AWS sends a confirmation email first
  endpoint  = var.alert_email
}

resource "aws_cloudwatch_metric_alarm" "pass_rate" {
  for_each            = toset(local.suites)
  alarm_name          = "${var.name_prefix}-${each.key}-pass-rate"
  alarm_description   = "Pass rate of the ${each.key} suite dropped below ${var.pass_rate_threshold}%"
  namespace           = local.metrics_namespace
  metric_name         = "PassRate"
  dimensions          = { Suite = each.key }
  statistic           = "Minimum"
  period              = 3600
  evaluation_periods  = 1
  comparison_operator = "LessThanThreshold"
  threshold           = var.pass_rate_threshold
  treat_missing_data  = "notBreaching" # no run in the hour is not a failure
  alarm_actions       = [aws_sns_topic.alerts.arn]
  ok_actions          = [aws_sns_topic.alerts.arn]
}

# messages that failed 3 times land here: a parser bug, not a test failure
resource "aws_cloudwatch_metric_alarm" "dlq" {
  alarm_name          = "${var.name_prefix}-results-dlq-not-empty"
  namespace           = "AWS/SQS"
  metric_name         = "ApproximateNumberOfMessagesVisible"
  dimensions          = { QueueName = aws_sqs_queue.results_dlq.name }
  statistic           = "Maximum"
  period              = 300
  evaluation_periods  = 1
  comparison_operator = "GreaterThanThreshold"
  threshold           = 0
  alarm_actions       = [aws_sns_topic.alerts.arn]
}

resource "aws_cloudwatch_dashboard" "runs" {
  dashboard_name = "${var.name_prefix}-test-runs"
  dashboard_body = jsonencode({
    widgets = [
      {
        type = "metric", x = 0, y = 0, width = 12, height = 6
        properties = {
          title   = "Pass rate, %"
          region  = var.region
          stat    = "Minimum"
          period  = 3600
          yAxis   = { left = { min = 0, max = 100 } }
          metrics = [for s in local.suites : [local.metrics_namespace, "PassRate", "Suite", s]]
          annotations = {
            horizontal = [{ label = "threshold", value = var.pass_rate_threshold }]
          }
        }
      },
      {
        type = "metric", x = 12, y = 0, width = 12, height = 6
        properties = {
          # metrics: not flatten(): it is recursive and would turn the list of metrics into a list of strings
          title   = "Failed + broken tests"
          region  = var.region
          stat    = "Sum"
          period  = 3600
          view    = "bar"
          metrics = concat([for s in local.suites : [local.metrics_namespace, "Failed", "Suite", s]], [for s in local.suites : [local.metrics_namespace, "Broken", "Suite", s]])
        }
      },
      {
        type = "metric", x = 0, y = 6, width = 12, height = 6
        properties = {
          title   = "Run duration, s"
          region  = var.region
          stat    = "Maximum"
          period  = 3600
          metrics = [for s in local.suites : [local.metrics_namespace, "DurationSeconds", "Suite", s]]
        }
      },
      {
        type = "metric", x = 12, y = 6, width = 12, height = 6
        properties = {
          title  = "Pipeline health"
          region = var.region
          period = 300
          metrics = [
            ["AWS/Lambda", "Errors", "FunctionName", aws_lambda_function.parser.function_name, { stat = "Sum" }],
            ["AWS/SQS", "ApproximateNumberOfMessagesVisible", "QueueName", aws_sqs_queue.results_dlq.name, { stat = "Maximum", label = "DLQ depth" }]
          ]
        }
      }
    ]
  })
}
