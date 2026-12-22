resource "aws_eks_cluster" "this" {
  name     = local.name
  version  = var.kubernetes_version
  role_arn = aws_iam_role.this["cluster"].arn

  vpc_config {
    subnet_ids = aws_subnet.public[*].id
    # GitHub runners have no fixed IP, so the API is public; every request still needs IAM credentials
    endpoint_public_access  = true
    endpoint_private_access = true
  }

  access_config {
    authentication_mode                         = "API"
    bootstrap_cluster_creator_admin_permissions = true # the deploy role of the workflow, nobody else
  }

  upgrade_policy {
    support_type = "STANDARD" # never slide into paid extended support
  }

  depends_on = [aws_iam_role_policy_attachment.cluster]
}

resource "aws_eks_node_group" "this" {
  cluster_name    = aws_eks_cluster.this.name
  node_group_name = local.name
  node_role_arn   = aws_iam_role.this["node"].arn
  subnet_ids      = aws_subnet.public[*].id
  ami_type        = "AL2023_x86_64_STANDARD"
  instance_types  = [var.node_type]
  capacity_type   = "ON_DEMAND" # a reclaimed spot node would fail a test in the middle
  disk_size       = 30

  scaling_config {
    desired_size = var.node_count
    min_size     = var.node_count
    max_size     = var.node_count
  }

  # also the order of destroy: the nodes need their rights and the way out until they are gone
  depends_on = [
    aws_iam_role_policy_attachment.node,
    aws_route.internet,
    aws_route_table_association.public,
  ]
}

# gives a pod the role of its service account
resource "aws_eks_addon" "pod_identity" {
  cluster_name = aws_eks_cluster.this.name
  addon_name   = "eks-pod-identity-agent"
  depends_on   = [aws_eks_node_group.this]
}

resource "aws_eks_pod_identity_association" "video" {
  cluster_name    = aws_eks_cluster.this.name
  namespace       = "selenium"
  service_account = "selenium-grid-selenium-serviceaccount" # created by the Helm chart (release selenium-grid)
  role_arn        = aws_iam_role.this["video"].arn
}
