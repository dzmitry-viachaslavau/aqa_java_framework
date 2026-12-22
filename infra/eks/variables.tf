variable "region" {
  type    = string
  default = "eu-north-1"
}

variable "name_prefix" {
  description = "Must match name_prefix of infra/bootstrap: the deploy role is limited to these names"
  type        = string
  default     = "aqa"
}

variable "kubernetes_version" {
  description = "Must be in standard support: extended support costs 0.60 USD per hour instead of 0.10"
  type        = string
  default     = "1.36"
}

variable "node_type" {
  description = "x86 only: the Toolshop images have no arm64 build"
  type        = string
  default     = "m7i-flex.large" # 2 vCPU, 8 GB, allowed on the AWS Free plan
}

variable "node_count" {
  description = "3 nodes: the stand, the Hub with KEDA and up to 4 Chrome pods"
  type        = number
  default     = 3
}
