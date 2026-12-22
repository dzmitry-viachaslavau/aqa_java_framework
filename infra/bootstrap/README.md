# AWS bootstrap

One-time setup of the AWS account for `.github/workflows/aws-deploy.yml`. Applied by hand, from a laptop,
with a short-lived IAM Identity Center session: nobody (GitHub included) holds long-lived AWS keys.

| Resource | Why |
|---|---|
| S3 bucket `aqa-tf-state-<account>` | Remote state of `infra/terraform` (versioned, lock file in the bucket, no DynamoDB) |
| OIDC provider `token.actions.githubusercontent.com` | GitHub Actions jobs exchange their OIDC token for 1-hour AWS credentials |
| Role `aqa-github-deploy` | Assumed only by jobs of this repository in the GitHub environment `aws` |
| Policy `aqa-service-boundary` | Permissions boundary of every role of `infra/terraform` |
| Policy `aqa-github-deploy-eks` | Extra rights of the deploy role for `infra/eks`: the cluster `aqa-grid`, its network, roles and video bucket |
| Policy `aqa-eks-boundary` | Permissions boundary of every role of `infra/eks`: no `RunInstances`, no IAM |

## Least privilege

The deploy role manages only resources named `aqa-*` in one region. It can create IAM roles (the Lambdas and
the state machine need them), which is the usual way to escalate privileges, so:

- a role can be created or get an inline policy only with the `aqa-service-boundary` boundary: whatever
  policy the workflow writes, the role can't do more than read/write test results, consume the queue,
  publish metrics, write logs and invoke `aqa-*` functions;
- roles of the EKS cluster need other rights, so they have a boundary of their own, `aqa-eks-boundary`, and only
  four AWS managed policies can be attached to them;
- network resources are changed and deleted only if they carry the `Project` tag that Terraform sets on creation;
- the deploy role can't change itself (explicit deny).

## Apply

```bash
aws sso login --profile aqa
export AWS_PROFILE=aqa
cd infra/bootstrap
terraform init
terraform apply
```

Put the three outputs into **Settings → Environments → aws → Environment variables** of the repository:
`AWS_ROLE_ARN`, `TF_STATE_BUCKET`, `PERMISSIONS_BOUNDARY`. Optionally add `ALERT_EMAIL`: the CloudWatch
alarms are sent there (AWS first sends a confirmation email to that address, after each new deploy).

The state of this stack is local (`terraform.tfstate`, git-ignored): it creates the bucket the other state
lives in. Keep the file; if it is lost, `terraform import` the four resources.

## Run

Actions → **AWS deploy** → Run workflow:

- `run`: deploy, run the suite in the runner Lambda against the public Toolshop, destroy;
- `deploy`: the same but keep the stack (to look at the CloudWatch dashboard); remove it later with `destroy`.

Cost of a run is within the AWS free tier (Lambda, Step Functions, SQS, S3); CloudWatch custom metrics are
billed per hour only while they are published.
