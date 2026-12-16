variable "region" {
  type    = string
  default = "eu-central-1"
}

variable "name_prefix" {
  type    = string
  default = "aqa"
}

variable "results_retention_days" {
  type    = number
  default = 30
}

variable "parser_jar" {
  description = "Path to the results-parser Lambda jar (mvn -f aws-lambda package)"
  type        = string
  default     = "../../aws-lambda/target/aws-lambda.jar"
}

variable "lambda_architecture" {
  description = "arm64 (Graviton, ~20% cheaper) in AWS; x86_64 in LocalStack on an x86 GitHub runner"
  type        = string
  default     = "arm64"
}

variable "pass_rate_threshold" {
  description = "Alarm fires when a run's pass rate (%) is below this value"
  type        = number
  default     = 95
}

variable "alert_email" {
  description = "Email for alarm notifications; empty means no subscription"
  type        = string
  default     = ""
}

variable "runner_zip" {
  description = "Path to the test-runner Lambda package (mvn package -Plambda -DskipTests)"
  type        = string
  default     = "../../target/aqa-tests-lambda.zip"
}

variable "api_url" {
  description = "Toolshop API the runner tests: the stand on the CI runner for LocalStack, the public site in AWS"
  type        = string
  default     = "https://api.practicesoftwaretesting.com"
}

# Accounts of the stand (CUSTOMER_EMAIL, CUSTOMER_PASSWORD, ADMIN_EMAIL, ADMIN_PASSWORD) as Lambda variables.
# Good enough for the demo accounts of Toolshop; real secrets would go to Secrets Manager.
variable "test_env" {
  description = "Extra environment variables of the test runner (accounts of the stand)"
  type        = map(string)
  default     = {}
  sensitive   = true
}

variable "permissions_boundary" {
  description = "ARN of the boundary policy from infra/bootstrap (required by the deploy role in AWS); null in LocalStack"
  type        = string
  default     = null
}
