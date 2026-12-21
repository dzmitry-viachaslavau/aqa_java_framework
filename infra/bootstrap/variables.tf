variable "region" {
  type    = string
  default = "eu-north-1"
}

variable "name_prefix" {
  description = "Must match name_prefix of infra/terraform: the deploy role is limited to these names"
  type        = string
  default     = "aqa"
}

variable "github_repo" {
  # GitHub puts the numeric ids into the "sub" claim of repositories created after 2026-07-15:
  # a new owner of a recycled name can't get the role. Ids: https://api.github.com/repos/<owner>/<name>
  description = "owner@owner-id/name@repo-id of the repository whose workflow may assume the deploy role"
  type        = string
  default     = "dzmitry-viachaslavau@45482457/aqa_java_framework@1482442897"
}

variable "github_environment" {
  description = "GitHub environment of the deploy job; only jobs in it get AWS credentials"
  type        = string
  default     = "aws"
}
