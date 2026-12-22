# Rights for infra/eks (.github/workflows/eks-grid.yml), apart from deploy-policy.tf: a cluster needs a network and
# roles of another kind than the Lambdas.
locals {
  eks_name = "${local.prefix}-grid"
  # the only AWS policies the workflow may attach to a role
  eks_managed_policies = [for name in [
    "AmazonEKSClusterPolicy", "AmazonEKSWorkerNodePolicy", "AmazonEKS_CNI_Policy", "AmazonEC2ContainerRegistryPullOnly",
  ] : "arn:aws:iam::aws:policy/${name}"]
}

resource "aws_iam_policy" "github_deploy_eks" {
  name   = "${local.prefix}-github-deploy-eks"
  policy = data.aws_iam_policy_document.github_deploy_eks.json
}

resource "aws_iam_role_policy_attachment" "github_deploy_eks" {
  role       = aws_iam_role.github_deploy.name
  policy_arn = aws_iam_policy.github_deploy_eks.arn
}

data "aws_iam_policy_document" "github_deploy_eks" {
  statement {
    sid     = "Cluster"
    actions = ["eks:*"]
    resources = [for kind in ["cluster", "nodegroup", "addon", "podidentityassociation", "access-entry"] :
    "arn:aws:eks:${local.arn_tail}:${kind}/${local.eks_name}*"]
  }
  statement {
    sid       = "ReadEks" # no resource-level permissions
    actions   = ["eks:ListClusters", "eks:DescribeAddonVersions", "eks:DescribeClusterVersions"]
    resources = ["*"]
  }

  # Network of the cluster. New resources have no tag to check yet, so creation is limited only by the region;
  # changing and deleting needs the Project tag that Terraform puts on everything it creates.
  statement {
    sid = "CreateNetwork"
    actions = [
      "ec2:CreateVpc", "ec2:CreateSubnet", "ec2:CreateInternetGateway", "ec2:CreateRouteTable",
      "ec2:Describe*",
    ]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }
  statement {
    sid       = "TagNewNetwork" # only while creating: tagging somebody else's resource would unlock the statement below
    actions   = ["ec2:CreateTags"]
    resources = ["arn:aws:ec2:${local.arn_tail}:*"]
    condition {
      test     = "StringEquals"
      variable = "ec2:CreateAction"
      values   = ["CreateVpc", "CreateSubnet", "CreateInternetGateway", "CreateRouteTable"]
    }
  }
  statement {
    sid = "ManageNetwork"
    actions = [
      "ec2:DeleteVpc", "ec2:ModifyVpcAttribute", "ec2:DeleteSubnet", "ec2:ModifySubnetAttribute",
      "ec2:AttachInternetGateway", "ec2:DetachInternetGateway", "ec2:DeleteInternetGateway",
      "ec2:DeleteRouteTable", "ec2:CreateRoute", "ec2:ReplaceRoute", "ec2:DeleteRoute",
      "ec2:AssociateRouteTable", "ec2:DisassociateRouteTable",
    ]
    resources = ["arn:aws:ec2:${local.arn_tail}:*"]
    condition {
      test     = "StringEquals"
      variable = "aws:ResourceTag/Project"
      values   = ["aqa-java-framework"]
    }
  }
  statement {
    sid       = "LeftoverInterfaces" # the pod network can leave them behind, and they block the deletion of a subnet
    actions   = ["ec2:DeleteNetworkInterface"]
    resources = ["arn:aws:ec2:${local.arn_tail}:network-interface/*"]
    condition {
      test     = "StringEquals"
      variable = "aws:ResourceTag/cluster.k8s.amazonaws.com/name"
      values   = [local.eks_name]
    }
  }

  statement {
    sid       = "VideoBucket"
    actions   = ["s3:*"]
    resources = ["arn:aws:s3:::${local.eks_name}-videos-*", "arn:aws:s3:::${local.eks_name}-videos-*/*"]
  }

  # Same rule as for the Lambda roles (deploy-policy.tf), with a boundary of its own
  statement {
    sid       = "CreateBoundedEksRoles"
    actions   = ["iam:CreateRole", "iam:PutRolePolicy", "iam:PutRolePermissionsBoundary"]
    resources = ["arn:aws:iam::${local.account}:role/${local.eks_name}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PermissionsBoundary"
      values   = [aws_iam_policy.eks_boundary.arn]
    }
  }
  statement {
    sid       = "AttachEksPolicies"
    actions   = ["iam:AttachRolePolicy", "iam:DetachRolePolicy"]
    resources = ["arn:aws:iam::${local.account}:role/${local.eks_name}-*"]
    condition {
      test     = "ArnEquals"
      variable = "iam:PolicyARN"
      values   = local.eks_managed_policies
    }
  }
  statement {
    sid       = "PassEksRoles"
    actions   = ["iam:PassRole"]
    resources = ["arn:aws:iam::${local.account}:role/${local.eks_name}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PassedToService"
      values   = ["eks.amazonaws.com", "ec2.amazonaws.com", "pods.eks.amazonaws.com"]
    }
  }
  statement {
    sid       = "EksServiceRoles" # AWS creates these two once per account, on the first cluster and node group
    actions   = ["iam:CreateServiceLinkedRole"]
    resources = ["arn:aws:iam::${local.account}:role/aws-service-role/*"]
    condition {
      test     = "StringEquals"
      variable = "iam:AWSServiceName"
      values   = ["eks.amazonaws.com", "eks-nodegroup.amazonaws.com"]
    }
  }
  statement {
    sid       = "ReadServiceRoles" # CreateNodegroup checks that its service role exists
    actions   = ["iam:GetRole"]
    resources = ["arn:aws:iam::${local.account}:role/aws-service-role/*"]
  }
  statement {
    sid       = "ReadQuota" # the workflow checks the vCPU limit before it creates anything
    actions   = ["servicequotas:GetServiceQuota"]
    resources = ["*"]
  }
}

# The most a role of infra/eks may ever do. No ec2:RunInstances and no iam:*, so the roles the workflow creates
# can't start machines or widen their rights; the node group itself is run by the service role of EKS.
resource "aws_iam_policy" "eks_boundary" {
  name   = "${local.prefix}-eks-boundary"
  policy = data.aws_iam_policy_document.eks_boundary.json
}

data "aws_iam_policy_document" "eks_boundary" {
  statement {
    sid = "NodesAndPodNetwork" # AmazonEKSWorkerNodePolicy and AmazonEKS_CNI_Policy
    actions = [
      "ec2:Describe*", "ec2:CreateNetworkInterface", "ec2:AttachNetworkInterface", "ec2:DetachNetworkInterface",
      "ec2:DeleteNetworkInterface", "ec2:ModifyNetworkInterfaceAttribute", "ec2:AssignPrivateIpAddresses",
      "ec2:UnassignPrivateIpAddresses", "ec2:CreateTags",
      "eks:DescribeCluster", "eks-auth:AssumeRoleForPodIdentity",
    ]
    resources = ["*"]
  }
  statement {
    sid       = "ControlPlaneReads" # the part of AmazonEKSClusterPolicy a cluster without load balancers uses
    actions   = ["autoscaling:Describe*", "elasticloadbalancing:Describe*", "kms:DescribeKey"]
    resources = ["*"]
  }
  statement {
    sid = "PullImages"
    actions = [
      "ecr:GetAuthorizationToken", "ecr:BatchCheckLayerAvailability", "ecr:GetDownloadUrlForLayer", "ecr:BatchGetImage",
      "ecr:BatchImportUpstreamImage",
    ]
    resources = ["*"]
  }
  statement {
    sid       = "Videos"
    actions   = ["s3:PutObject", "s3:GetObject", "s3:ListBucket"]
    resources = ["arn:aws:s3:::${local.eks_name}-videos-*", "arn:aws:s3:::${local.eks_name}-videos-*/*"]
  }
}
