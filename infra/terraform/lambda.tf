resource "aws_iam_role" "parser" {
  name                 = "${var.name_prefix}-results-parser"
  permissions_boundary = var.permissions_boundary
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "lambda.amazonaws.com" }
    }]
  })
}

data "aws_iam_policy_document" "parser" {
  statement {
    sid       = "ReadResultsWriteSummary"
    actions   = ["s3:GetObject", "s3:PutObject"]
    resources = ["${aws_s3_bucket.results.arn}/runs/*"]
  }
  statement {
    sid       = "ListRuns"
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.results.arn]
  }
  statement {
    sid       = "ConsumeQueue"
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.results.arn]
  }
  statement {
    sid       = "Metrics"
    actions   = ["cloudwatch:PutMetricData"]
    resources = ["*"] # PutMetricData has no resource ARN, the condition narrows it
    condition {
      test     = "StringEquals"
      variable = "cloudwatch:namespace"
      values   = [local.metrics_namespace]
    }
  }
  statement {
    sid       = "Logs"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.parser.arn}:*"]
  }
}

resource "aws_iam_role_policy" "parser" {
  role   = aws_iam_role.parser.id
  policy = data.aws_iam_policy_document.parser.json
}

# created by Terraform, so it has a retention and is removed on destroy
resource "aws_cloudwatch_log_group" "parser" {
  name              = "/aws/lambda/${var.name_prefix}-results-parser"
  retention_in_days = 14
}

resource "aws_lambda_function" "parser" {
  function_name    = "${var.name_prefix}-results-parser"
  role             = aws_iam_role.parser.arn
  runtime          = "java21"
  architectures    = [var.lambda_architecture]
  handler          = "aws.parser.ResultsParserHandler::handleRequest"
  filename         = var.parser_jar
  source_code_hash = filebase64sha256(var.parser_jar)
  memory_size      = 512
  timeout          = local.parser_timeout
  environment {
    variables = {
      METRICS_NAMESPACE = local.metrics_namespace
      JAVA_TOOL_OPTIONS = "-XX:+TieredCompilation -XX:TieredStopAtLevel=1" # faster cold start
    }
  }
  depends_on = [aws_cloudwatch_log_group.parser, aws_iam_role_policy.parser]
}

resource "aws_lambda_event_source_mapping" "parser" {
  event_source_arn        = aws_sqs_queue.results.arn
  function_name           = aws_lambda_function.parser.arn
  batch_size              = 5
  function_response_types = ["ReportBatchItemFailures"] # one bad run does not retry the whole batch
}
