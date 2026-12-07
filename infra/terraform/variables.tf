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
