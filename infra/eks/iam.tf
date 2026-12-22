data "aws_iam_policy_document" "assume" {
  for_each = {
    cluster = { service = "eks.amazonaws.com", actions = ["sts:AssumeRole"] }
    node    = { service = "ec2.amazonaws.com", actions = ["sts:AssumeRole"] }
    video   = { service = "pods.eks.amazonaws.com", actions = ["sts:AssumeRole", "sts:TagSession"] } # Pod Identity
  }
  statement {
    actions = each.value.actions
    principals {
      type        = "Service"
      identifiers = [each.value.service]
    }
  }
}

resource "aws_iam_role" "this" {
  for_each             = data.aws_iam_policy_document.assume
  name                 = "${local.name}-${each.key}"
  assume_role_policy   = each.value.json
  permissions_boundary = local.boundary
}

resource "aws_iam_role_policy_attachment" "cluster" {
  role       = aws_iam_role.this["cluster"].name
  policy_arn = "arn:aws:iam::aws:policy/AmazonEKSClusterPolicy"
}

resource "aws_iam_role_policy_attachment" "node" {
  for_each   = toset(["AmazonEKSWorkerNodePolicy", "AmazonEKS_CNI_Policy", "AmazonEC2ContainerRegistryPullOnly"])
  role       = aws_iam_role.this["node"].name
  policy_arn = "arn:aws:iam::aws:policy/${each.key}"
}

# the recorders in the Chrome pods upload videos; the nodes themselves have no access to the bucket
resource "aws_iam_role_policy" "video" {
  name = "upload-videos"
  role = aws_iam_role.this["video"].id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:PutObject", "s3:GetObject"], Resource = "${aws_s3_bucket.videos.arn}/*" },
      { Effect = "Allow", Action = "s3:ListBucket", Resource = aws_s3_bucket.videos.arn },
    ]
  })
}
