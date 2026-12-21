# What the deploy workflow may do: manage the resources of infra/terraform, all named "<prefix>-*",
# in one region of this account. Nothing else in the account is reachable with this role.
locals {
  arn_tail = "${var.region}:${local.account}"
}

data "aws_iam_policy_document" "github_deploy" {
  statement {
    sid       = "StateBucket"
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.tf_state.arn]
  }
  statement {
    sid       = "StateObjects" # DeleteObject: the lock file of use_lockfile is removed after each run
    actions   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
    resources = ["${aws_s3_bucket.tf_state.arn}/*"]
  }

  statement {
    sid       = "ResultsBucket"
    actions   = ["s3:*"]
    resources = ["arn:aws:s3:::${local.prefix}-test-results-*", "arn:aws:s3:::${local.prefix}-test-results-*/*"]
  }
  statement {
    sid       = "Queues"
    actions   = ["sqs:*"]
    resources = ["arn:aws:sqs:${local.arn_tail}:${local.prefix}-*"]
  }
  statement {
    sid       = "Topics"
    actions   = ["sns:*"]
    resources = ["arn:aws:sns:${local.arn_tail}:${local.prefix}-*"]
  }
  statement {
    sid       = "Functions"
    actions   = ["lambda:*"]
    resources = ["arn:aws:lambda:${local.arn_tail}:function:${local.prefix}-*"]
  }
  statement {
    sid = "EventSourceMappings" # SQS -> parser; Create and List have no resource-level permissions
    actions = [
      "lambda:CreateEventSourceMapping", "lambda:GetEventSourceMapping", "lambda:UpdateEventSourceMapping",
      "lambda:DeleteEventSourceMapping", "lambda:ListEventSourceMappings",
    ]
    resources = ["*"]
  }
  statement {
    sid       = "EventSourceMappingTags" # default_tags; the mapping gets a random UUID, not the "<prefix>-" name
    actions   = ["lambda:TagResource", "lambda:UntagResource", "lambda:ListTags"]
    resources = ["arn:aws:lambda:${local.arn_tail}:event-source-mapping:*"]
  }
  statement {
    sid       = "LogGroups"
    actions   = ["logs:*"]
    resources = ["arn:aws:logs:${local.arn_tail}:log-group:/aws/lambda/${local.prefix}-*"]
  }
  statement {
    sid       = "ReadLogs" # terraform refresh and "aws logs tail" in the workflow
    actions   = ["logs:DescribeLogGroups", "logs:ListTagsForResource"]
    resources = ["*"]
  }
  statement {
    sid     = "StateMachines"
    actions = ["states:*"]
    resources = [
      "arn:aws:states:${local.arn_tail}:stateMachine:${local.prefix}-*",
      "arn:aws:states:${local.arn_tail}:execution:${local.prefix}-*:*",
    ]
  }
  statement {
    sid       = "ValidateStateMachine" # terraform plan checks the definition before the state machine exists
    actions   = ["states:ValidateStateMachineDefinition"]
    resources = ["*"]
  }
  statement {
    sid     = "AlarmsAndDashboard"
    actions = ["cloudwatch:*"]
    resources = [
      "arn:aws:cloudwatch:${local.arn_tail}:alarm:${local.prefix}-*",
      "arn:aws:cloudwatch::${local.account}:dashboard/${local.prefix}-*",
    ]
  }
  statement {
    sid       = "ReadMetrics" # the workflow checks that the parser published metrics
    actions   = ["cloudwatch:ListMetrics", "cloudwatch:GetMetricData", "cloudwatch:GetMetricStatistics"]
    resources = ["*"]
  }

  # Roles of the Lambdas and the state machine. Create and inline policies only with the boundary below,
  # so a role made by the workflow can never have more rights than the boundary, whatever its policy says.
  statement {
    sid       = "CreateBoundedRoles"
    actions   = ["iam:CreateRole", "iam:PutRolePolicy", "iam:PutRolePermissionsBoundary"]
    resources = ["arn:aws:iam::${local.account}:role/${local.prefix}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PermissionsBoundary"
      values   = [aws_iam_policy.service_boundary.arn]
    }
  }
  statement {
    sid = "ManageRoles"
    actions = [
      "iam:DeleteRole", "iam:GetRole", "iam:UpdateRole", "iam:UpdateAssumeRolePolicy",
      "iam:TagRole", "iam:UntagRole", "iam:ListRoleTags", "iam:ListInstanceProfilesForRole",
      "iam:GetRolePolicy", "iam:DeleteRolePolicy", "iam:ListRolePolicies", "iam:ListAttachedRolePolicies",
    ]
    resources = ["arn:aws:iam::${local.account}:role/${local.prefix}-*"]
  }
  statement {
    sid       = "ReadBoundary"
    actions   = ["iam:GetPolicy", "iam:GetPolicyVersion"]
    resources = [aws_iam_policy.service_boundary.arn]
  }
  statement {
    sid       = "PassServiceRoles"
    actions   = ["iam:PassRole"]
    resources = ["arn:aws:iam::${local.account}:role/${local.prefix}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PassedToService"
      values   = ["lambda.amazonaws.com", "states.amazonaws.com"]
    }
  }
  # the deploy role matches "<prefix>-*" too: it must not be able to widen its own rights
  statement {
    sid       = "NotItself"
    effect    = "Deny"
    actions   = ["iam:*"]
    resources = [aws_iam_role.github_deploy.arn]
  }
}

# The most a role of infra/terraform may ever do: what the parser, the runner and the state machine need.
resource "aws_iam_policy" "service_boundary" {
  name   = "${local.prefix}-service-boundary"
  policy = data.aws_iam_policy_document.service_boundary.json
}

data "aws_iam_policy_document" "service_boundary" {
  statement {
    sid       = "Results"
    actions   = ["s3:GetObject", "s3:PutObject", "s3:ListBucket"]
    resources = ["arn:aws:s3:::${local.prefix}-test-results-*", "arn:aws:s3:::${local.prefix}-test-results-*/*"]
  }
  statement {
    sid       = "Queue"
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes", "sqs:ChangeMessageVisibility"]
    resources = ["arn:aws:sqs:${local.arn_tail}:${local.prefix}-*"]
  }
  statement {
    sid       = "Metrics"
    actions   = ["cloudwatch:PutMetricData"]
    resources = ["*"]
  }
  statement {
    sid       = "Logs"
    actions   = ["logs:CreateLogGroup", "logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["arn:aws:logs:${local.arn_tail}:log-group:/aws/lambda/${local.prefix}-*"]
  }
  statement {
    sid       = "RunSuites"
    actions   = ["lambda:InvokeFunction"]
    resources = ["arn:aws:lambda:${local.arn_tail}:function:${local.prefix}-*"]
  }
}
