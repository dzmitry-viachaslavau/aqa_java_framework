# Test-runner Lambda: the API tests of the framework packaged as a Lambda (mvn package -Plambda -DskipTests).
# The package is ~53 MB, above the 50 MB limit of a direct upload, so it goes through S3.
resource "aws_s3_object" "runner_package" {
  bucket      = aws_s3_bucket.results.id
  key         = "artifacts/aqa-tests-lambda-${filemd5(var.runner_zip)}.zip" # a new key per build redeploys the function
  source      = var.runner_zip
  source_hash = filemd5(var.runner_zip)
}

resource "aws_iam_role" "runner" {
  name                 = "${var.name_prefix}-test-runner"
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

data "aws_iam_policy_document" "runner" {
  statement {
    sid       = "WriteResults"
    actions   = ["s3:PutObject"]
    resources = ["${aws_s3_bucket.results.arn}/runs/*"]
  }
  statement {
    sid       = "Logs"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.runner.arn}:*"]
  }
}

resource "aws_iam_role_policy" "runner" {
  role   = aws_iam_role.runner.id
  policy = data.aws_iam_policy_document.runner.json
}

resource "aws_cloudwatch_log_group" "runner" {
  name              = "/aws/lambda/${var.name_prefix}-test-runner"
  retention_in_days = 14
}

resource "aws_lambda_function" "runner" {
  function_name = "${var.name_prefix}-test-runner"
  role          = aws_iam_role.runner.arn
  runtime       = "java21"
  architectures = [var.lambda_architecture]
  handler       = "lambda.TestRunnerHandler::handleRequest"
  s3_bucket     = aws_s3_object.runner_package.bucket
  s3_key        = aws_s3_object.runner_package.key
  # Lambda gives CPU in proportion to memory: 2 GB is ~1.2 vCPU for the 4 parallel test classes
  memory_size = 2048
  timeout     = 900 # the Lambda maximum; a smoke suite takes well under a minute
  environment {
    variables = merge(var.test_env, {
      RESULTS_BUCKET = aws_s3_bucket.results.id
      API_URL        = var.api_url
    })
  }
  depends_on = [aws_cloudwatch_log_group.runner, aws_iam_role_policy.runner]
}
