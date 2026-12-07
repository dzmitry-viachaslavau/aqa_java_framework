terraform {
  required_version = ">= 1.10" # since 1.10 the S3 backend has its own lock (use_lockfile), no DynamoDB needed
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
}

provider "aws" {
  region = var.region
  default_tags {
    tags = { Project = "aqa-java-framework", ManagedBy = "terraform" }
  }
}
