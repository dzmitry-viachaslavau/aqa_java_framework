variable "region" {
  type    = string
  default = "eu-central-1"
}

variable "name_prefix" {
  description = "Must match name_prefix of infra/terraform: the deploy role is limited to these names"
  type        = string
  default     = "aqa"
}

variable "github_repo" {
  description = "owner/name of the repository whose workflow may assume the deploy role"
  type        = string
  default     = "dzmitry-viachaslavau/aqa_java_framework"
}

variable "github_environment" {
  description = "GitHub environment of the deploy job; only jobs in it get AWS credentials"
  type        = string
  default     = "aws"
}
