resource "aws_s3_bucket" "results" {
  bucket_prefix = "${var.name_prefix}-test-results-" # bucket names are global, AWS adds the suffix
  force_destroy = true                               # destroy removes the bucket with its reports
}

resource "aws_s3_bucket_public_access_block" "results" {
  bucket                  = aws_s3_bucket.results.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_lifecycle_configuration" "results" {
  bucket = aws_s3_bucket.results.id
  rule {
    id     = "expire-runs"
    status = "Enabled"
    filter { prefix = "runs/" }
    expiration { days = var.results_retention_days }
  }
}

# one event per run: only for the run.json marker written last, not for every *-result.json
resource "aws_s3_bucket_notification" "results" {
  bucket = aws_s3_bucket.results.id
  queue {
    queue_arn     = aws_sqs_queue.results.arn
    events        = ["s3:ObjectCreated:*"]
    filter_prefix = "runs/"
    filter_suffix = "run.json"
  }
  depends_on = [aws_sqs_queue_policy.results] # S3 checks it may write to the queue on creation
}
