terraform {
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
}

provider "aws" {
  region = "ap-southeast-2"
}

resource "aws_ecr_repository" "services" {
  for_each     = toset(["user-service", "product-service", "order-service", "api-gateway", "notification-service"])
  name         = "order-platform/${each.key}"
  force_delete = true
}