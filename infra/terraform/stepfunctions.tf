resource "aws_iam_role" "test_run" {
  name                 = "${var.name_prefix}-test-run"
  permissions_boundary = var.permissions_boundary
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "states.amazonaws.com" }
    }]
  })
}

data "aws_iam_policy_document" "test_run" {
  statement {
    sid       = "RunSuites"
    actions   = ["lambda:InvokeFunction"]
    resources = [aws_lambda_function.runner.arn, "${aws_lambda_function.runner.arn}:*"]
  }
  statement {
    sid       = "WriteMarker"
    actions   = ["s3:PutObject"]
    resources = ["${aws_s3_bucket.results.arn}/runs/*"]
  }
}

resource "aws_iam_role_policy" "test_run" {
  role   = aws_iam_role.test_run.id
  policy = data.aws_iam_policy_document.test_run.json
}

# Input: {"runId": "42", "suites": [{"suite": "smoke", "tags": "smoke & !db"}, ...]}
resource "aws_sfn_state_machine" "test_run" {
  name     = "${var.name_prefix}-test-run"
  role_arn = aws_iam_role.test_run.arn
  definition = templatefile("${path.module}/statemachine/test-run.asl.json", {
    runner_arn = aws_lambda_function.runner.arn
    bucket     = aws_s3_bucket.results.id
  })
}
