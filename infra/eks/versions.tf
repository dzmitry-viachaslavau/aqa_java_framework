# Short-lived EKS cluster for Selenium Grid (.github/workflows/eks-grid.yml): created for one UI run and destroyed
# after it. Own state, apart from infra/terraform, so neither stack can touch the other.
terraform {
  required_version = ">= 1.10"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
}

provider "aws" {
  region = var.region
  default_tags {
    # the deploy role may change and delete only network resources with this Project tag (infra/bootstrap)
    tags = { Project = "aqa-java-framework", ManagedBy = "terraform", Stack = "eks" }
  }
}

data "aws_caller_identity" "current" {}

locals {
  account = data.aws_caller_identity.current.account_id
  name    = "${var.name_prefix}-grid"
  # every role of this stack carries it, the deploy role can't create one without
  boundary = "arn:aws:iam::${local.account}:policy/${var.name_prefix}-eks-boundary"
}
