# Session videos on their way from the Chrome pods to the runner, where the Allure extension picks them up
resource "aws_s3_bucket" "videos" {
  bucket        = "${local.name}-videos-${local.account}"
  force_destroy = true # destroy removes the videos too: the needed ones are in the Allure report
}

resource "aws_s3_bucket_public_access_block" "videos" {
  bucket                  = aws_s3_bucket.videos.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}
