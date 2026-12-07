resource "aws_sqs_queue" "results_dlq" {
  name                      = "${var.name_prefix}-test-results-dlq"
  message_retention_seconds = 1209600 # 14 days, the SQS maximum
}

resource "aws_sqs_queue" "results" {
  name                       = "${var.name_prefix}-test-results"
  visibility_timeout_seconds = 6 * local.parser_timeout # AWS advice: >= 6x the Lambda timeout
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.results_dlq.arn
    maxReceiveCount     = 3 # after 3 failed attempts the message goes to the DLQ
  })
}

data "aws_iam_policy_document" "results_queue" {
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.results.arn]
    principals {
      type        = "Service"
      identifiers = ["s3.amazonaws.com"]
    }
    condition { # only our bucket, not any bucket in AWS
      test     = "ArnEquals"
      variable = "aws:SourceArn"
      values   = [aws_s3_bucket.results.arn]
    }
  }
}

resource "aws_sqs_queue_policy" "results" {
  queue_url = aws_sqs_queue.results.id
  policy    = data.aws_iam_policy_document.results_queue.json
}
