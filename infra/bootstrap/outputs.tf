# values for Settings -> Environments -> aws -> Variables of the repository
output "AWS_ROLE_ARN" { value = aws_iam_role.github_deploy.arn }
output "TF_STATE_BUCKET" { value = aws_s3_bucket.tf_state.bucket }
output "PERMISSIONS_BOUNDARY" { value = aws_iam_policy.service_boundary.arn }
