@@ 1 | MODULE | Phase 8 — Infrastructure as Code with Terraform | The Terraform workflow, HCL, state and locking, modules and environments, ShipIt's AWS stack, and Terraform in CI |
# Phase 8: Infrastructure as Code with Terraform

So far ShipIt has run on a kind cluster that you created by hand. Production needs a VPC, an EKS cluster, an RDS Postgres database, IAM roles, an ECR repository and DNS records. Building those by clicking in the AWS console is slow, error-prone and impossible to review or repeat. Infrastructure as Code (IaC) describes them in files that live in Git, go through pull requests, and can rebuild an environment from nothing.

This phase uses **Terraform** (and its open-source fork **OpenTofu**, which accepts almost the same code). You learn the plan/apply workflow, the HCL language, why state is the heart of Terraform and how to store and lock it safely, how modules turn copy-paste into reusable building blocks, how ShipIt's AWS stack fits together, and how to run Terraform from a pipeline with plan-on-PR and drift detection. It connects directly with your AWS SAA studies: the same VPC, subnet, security group and IAM ideas, now written as code.

```mermaid
flowchart LR
    A["IaC and the workflow"] --> B["HCL building blocks"]
    B --> C["State and locking"]
    C --> D["Modules and environments"]
    D --> E["ShipIt on AWS"]
    E --> F["Terraform in CI"]
```

**Prerequisites:** an AWS account (use a sandbox; resources cost money), the AWS CLI, Terraform 1.x or OpenTofu (verify current version).

@@ 2 | MODULE | Terraform basics | What IaC is, the core workflow, the HCL language and how state works | MUST
# Terraform basics

Terraform reads `.tf` files that declare resources, compares them with what it recorded last time (state) and with what really exists in the cloud, and produces a plan: create this, change that, destroy the other. You approve the plan and Terraform calls the provider APIs. Three topics cover the workflow and its guarantees, the language features you use daily (providers, resources, variables, outputs, data sources, `for_each`), and state: what it contains, why it must be remote and locked, and how to repair it when reality and code disagree.

@@ 3 | TOPIC | IaC concepts and the Terraform workflow | Declarative infrastructure, providers, init, plan, apply, destroy, and idempotency | MUST
# IaC concepts and the Terraform workflow

## 1. In Simple Words

**Analogy: an architect's blueprint and a building contractor.** You don't tell the builder "lay a brick, then another". You hand over a blueprint. The contractor compares it with the current site, lists the work ("pour foundation, add two walls"), you sign off, and the work is done. If you change the blueprint later, the contractor only does the difference.

| Construction | Terraform |
|---|---|
| Blueprint | `.tf` configuration files |
| Contractor's site survey record | State file |
| Work list for sign-off | `terraform plan` |
| Doing the work | `terraform apply` |
| Specialist subcontractors (electric, plumbing) | Providers (AWS, Kubernetes, GitHub, Cloudflare) |
| Demolition | `terraform destroy` |

IaC means infrastructure is defined in versioned files. Terraform is declarative: you describe the end state, it works out the steps.

## 2. How It Works

**Why IaC**

| Problem with click-ops | IaC answer |
|---|---|
| Nobody knows how prod was built | The code is the documentation |
| Staging differs from prod | Same modules, different variables |
| Changes are not reviewed | Pull requests with a plan attached |
| Disaster recovery is guesswork | Re-apply the code in a new region or account |
| Drift from manual fixes | `plan` reveals differences |

**Declarative versus imperative tools.** Terraform, OpenTofu, CloudFormation and Pulumi (in code, but still desired-state) are declarative. Ansible is mostly used for configuring machines; shell scripts calling the AWS CLI are imperative and not idempotent by default.

**The core workflow**

| Command | What it does |
|---|---|
| `terraform init` | Downloads providers and modules, configures the backend; writes `.terraform.lock.hcl` |
| `terraform fmt` / `validate` | Formats code; checks syntax and internal consistency |
| `terraform plan -out=tfplan` | Refreshes state from real infrastructure, computes a diff, saves the plan |
| `terraform apply tfplan` | Executes exactly the saved plan |
| `terraform destroy` | Plans and executes deletion of everything in state |
| `terraform output` | Shows output values |

**Plan symbols:** `+` create, `-` destroy, `~` update in place, `-/+` destroy and re-create (replacement; read these carefully, a replaced database loses data), `<=` read a data source.

**Dependency graph.** Terraform builds a graph from references (`aws_subnet.a.id` inside another resource means "create the subnet first") and creates independent resources in parallel.

**Providers** are plugins pinned with version constraints. The lock file records exact versions and checksums; commit it.

**Terraform and OpenTofu.** Terraform moved to the Business Source License in 2023; OpenTofu is the open-source fork under the Linux Foundation. For the code in this plan they behave the same (verify current compatibility).

## 3. Worked Example

The smallest useful ShipIt resource: an ECR repository with immutable tags and scanning.

```hcl
terraform {
  required_version = ">= 1.6"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0" # verify current version
    }
  }
}

provider "aws" {
  region = "eu-west-1"
}

resource "aws_ecr_repository" "shipit_api" {
  name                 = "shipit-api"
  image_tag_mutability = "IMMUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

output "repository_url" {
  value = aws_ecr_repository.shipit_api.repository_url
}
```

Session:

```bash
terraform init
terraform plan -out=tfplan
#   + resource "aws_ecr_repository" "shipit_api" { ... }
# Plan: 1 to add, 0 to change, 0 to destroy.
terraform apply tfplan
terraform output repository_url
# "111122223333.dkr.ecr.eu-west-1.amazonaws.com/shipit-api"

terraform plan
# No changes. Your infrastructure matches the configuration.
```

The second plan shows no changes: Terraform is idempotent. If someone switches the repository to MUTABLE in the console, the next plan shows `~ image_tag_mutability = "MUTABLE" -> "IMMUTABLE"`, revealing the drift, and apply puts it back. The account ID in the output is the example account used throughout this plan.

## 4. Pitfalls

- **Applying without reading the plan.** A `-/+` on a database means data loss. Fix: always review; use `prevent_destroy` on critical resources.
- **Applying a different plan than the one reviewed.** Fix: `plan -out` then `apply tfplan`.
- **Unpinned provider versions.** A major provider release changes behaviour. Fix: `~>` constraints and a committed lock file.
- **Mixing console changes with Terraform.** Constant drift and surprises. Fix: Terraform-only for managed resources; read-only console access for most people.
- **Thinking Terraform is cloud-agnostic code.** The workflow is portable, resources are not. Fix: expect provider-specific code.

## 5. Try It

1. Apply the ECR example in a sandbox, change `scan_on_push` in the console, and run `plan`. Then add `lifecycle { prevent_destroy = true }` and try `terraform destroy`.
2. What does `-/+` mean in a plan, and why does it deserve extra care?

<details><summary>Answer</summary>
1. The plan shows an in-place update restoring `scan_on_push = true`. With `prevent_destroy`, destroy fails with an error saying the resource cannot be destroyed.
2. Destroy then re-create (replacement), usually because an immutable attribute changed. For stateful resources it means data loss or downtime.
</details>

## 6. Recall

Q: What does `terraform plan` do?
A: Refreshes state from real infrastructure and shows the changes needed to make it match the configuration, without applying them.

Q: Why use `terraform plan -out=tfplan` and `terraform apply tfplan`?
A: So exactly the reviewed plan is applied, with no new changes slipping in between.

Q: What is a Terraform provider?
A: A plugin that maps resources to an external API such as AWS, Kubernetes or GitHub.

Q: What does `-/+` in a plan mean?
A: The resource will be destroyed and re-created, typically because an attribute that cannot be updated in place changed.

@@ 3 | TOPIC | HCL building blocks | Resources, variables, locals, outputs, data sources, count and for_each, and expressions | MUST
# HCL building blocks

## 1. In Simple Words

**Analogy: a configurable kitchen order form.** The form has fixed dishes (resources), blanks you fill in per order (variables), notes the kitchen computes itself like "total price" (locals), things the kitchen tells you afterwards like a table number (outputs), and facts it looks up rather than cooks, like today's specials (data sources). "One of these per guest" is `for_each`.

| Order form | HCL |
|---|---|
| Dishes to make | `resource` blocks |
| Blanks filled per order | `variable` blocks |
| Kitchen's own calculations | `locals` |
| What you get told afterwards | `output` blocks |
| Looked-up facts | `data` blocks |
| "One per guest" | `count` / `for_each` |

HCL (HashiCorp Configuration Language) is declarative: blocks describe objects, expressions connect them, and Terraform works out the order from the references.

## 2. How It Works

| Block | Example | Notes |
|---|---|---|
| `variable` | `variable "env" { type = string }` | Inputs; set via `.tfvars`, `-var`, or `TF_VAR_env` |
| `locals` | `locals { name = "shipit-${var.env}" }` | Named expressions, avoid repetition |
| `resource` | `resource "aws_s3_bucket" "invoices" { ... }` | Address: `aws_s3_bucket.invoices` |
| `data` | `data "aws_availability_zones" "available" {}` | Reads existing things |
| `output` | `output "db_endpoint" { value = ... }` | Exposed to callers and `terraform output` |
| `module` | `module "vpc" { source = "..." }` | Reuse (next section) |

**Types:** `string`, `number`, `bool`, `list(T)`, `set(T)`, `map(T)`, `object({...})`, `tuple`. Add `validation` blocks to reject bad input, and `sensitive = true` to hide values in plan output (they are still stored in state).

**`count` versus `for_each`**

| | `count = 3` | `for_each = toset(["a","b"])` or a map |
|---|---|---|
| Addresses | `res[0]`, `res[1]` | `res["a"]`, `res["b"]` |
| Removing a middle item | Shifts indexes, re-creates later items | Only the removed key is destroyed |
| Use for | Simple on/off (`count = var.enabled ? 1 : 0`) | Collections of named things |

**Expressions:** interpolation `"${...}"`, conditionals `a ? b : c`, `for` expressions `[for s in var.subnets : s.cidr]`, functions (`cidrsubnet`, `merge`, `lookup`, `jsonencode`), and `dynamic` blocks for repeated nested blocks.

**Meta-arguments:** `depends_on` (only for hidden dependencies), `lifecycle { prevent_destroy, ignore_changes, create_before_destroy }`, `provider` (alias for multi-region).

**File conventions:** `main.tf`, `variables.tf`, `outputs.tf`, `versions.tf`, `terraform.tfvars` (per environment values).

## 3. Worked Example

An S3 bucket per ShipIt document type, with validation, locals and `for_each`:

```hcl
variable "env" {
  type        = string
  description = "Environment name"

  validation {
    condition     = contains(["dev", "staging", "prod"], var.env)
    error_message = "env must be dev, staging or prod."
  }
}

variable "buckets" {
  type = map(object({
    expire_days = number
  }))
  default = {
    invoices = { expire_days = 3650 }
    exports  = { expire_days = 30 }
  }
}

locals {
  prefix = "shipit-${var.env}"
  tags = {
    Project     = "shipit"
    Environment = var.env
    ManagedBy   = "terraform"
  }
}

resource "aws_s3_bucket" "this" {
  for_each = var.buckets
  bucket   = "${local.prefix}-${each.key}"
  tags     = local.tags
}

resource "aws_s3_bucket_lifecycle_configuration" "this" {
  for_each = var.buckets
  bucket   = aws_s3_bucket.this[each.key].id

  rule {
    id     = "expire"
    status = "Enabled"
    filter {}
    expiration {
      days = each.value.expire_days
    }
  }
}

output "bucket_names" {
  value = { for k, b in aws_s3_bucket.this : k => b.bucket }
}
```

With `env = "staging"` the plan creates `aws_s3_bucket.this["invoices"]` named `shipit-staging-invoices` and `aws_s3_bucket.this["exports"]` named `shipit-staging-exports`, each with its lifecycle rule. The output is `{ exports = "shipit-staging-exports", invoices = "shipit-staging-invoices" }` (maps print sorted by key). Removing `exports` from the map later destroys only that bucket. `env = "test"` fails at plan time with the validation message. (S3 bucket names are global, so a real setup adds an account-specific suffix; and S3 refuses to delete a non-empty bucket unless `force_destroy` is set.)

## 4. Pitfalls

- **`count` for collections.** Removing one item re-creates others. Fix: `for_each` with stable keys.
- **Overusing `depends_on`.** It hides the real graph and slows plans. Fix: rely on references; use `depends_on` only for invisible dependencies.
- **Believing `sensitive` encrypts.** Values are still in state in plain text. Fix: protect the state backend; keep secrets in Secrets Manager.
- **Hard-coded values everywhere.** Fix: variables with types, validation and sensible defaults.
- **`ignore_changes` to silence drift.** Fix: use it only for attributes managed elsewhere on purpose (for example, desired count managed by an autoscaler).

## 5. Try It

1. Add a `bool` variable `enable_exports` and create the `exports` bucket only when it is true, while keeping `for_each`.
2. Write a `for` expression that turns `["10.0.1.0/24","10.0.2.0/24"]` into a map from index to CIDR.

<details><summary>Answer</summary>
1. `for_each = { for k, v in var.buckets : k => v if k != "exports" || var.enable_exports }`, used in both resources.
2. `{ for i, cidr in var.cidrs : i => cidr }`, giving `{ 0 = "10.0.1.0/24", 1 = "10.0.2.0/24" }` (keys become strings in a map).
</details>

## 6. Recall

Q: What is the difference between `count` and `for_each`?
A: `count` creates indexed instances, so removing a middle one shifts the rest; `for_each` creates keyed instances, so only the removed key changes.

Q: What are locals for?
A: Named expressions computed inside a module to avoid repetition, such as a common name prefix or tag map.

Q: What does a data source do?
A: Reads information about existing infrastructure (for example availability zones or an AMI) without managing it.

Q: Does `sensitive = true` keep a value out of state?
A: No, it only hides it in CLI output; the value is still stored in state.

@@ 3 | TOPIC | Terraform state, remote backends and locking | What state holds, S3 backends with locking, import, moved blocks and state surgery | MUST
# Terraform state, remote backends and locking

## 1. In Simple Words

**Analogy: a warehouse inventory ledger.** The ledger says which item is on which shelf with which serial number. Without it, staff can't tell which boxes belong to which order. If two clerks edit the ledger at the same time, entries get lost, so only one may hold the pen at a time. The ledger itself is valuable and must be locked in the office safe.

| Warehouse | Terraform |
|---|---|
| Inventory ledger | State file (`terraform.tfstate`) |
| Serial numbers per shelf | Mapping from resource addresses to real IDs |
| One clerk holds the pen | State locking |
| Office safe | Remote backend: S3 with encryption and versioning |
| Adding an item that arrived without paperwork | `terraform import` / `import` blocks |
| Relabelling a shelf | `moved` blocks / `terraform state mv` |

State is how Terraform knows that `aws_db_instance.shipit` is the database `shipit-prod` in AWS. Lose it or corrupt it, and Terraform tries to create everything again.

## 2. How It Works

**What state contains:** every managed resource's address, real ID and attributes, outputs, and dependency information. It often contains secrets (database passwords, keys) in plain text.

**Local state is only for experiments.** Teams need a remote backend:

| Backend | Locking | Notes |
|---|---|---|
| S3 | Native S3 lock file (`use_lockfile = true`, Terraform 1.10+), or older DynamoDB table (deprecated; verify current version) | Enable versioning, encryption, block public access |
| HCP Terraform / Terraform Enterprise, Spacelift, env0 | Built in | Also run plans remotely, policy, UI |
| GCS, Azure Blob | Built in | For other clouds |

**Locking** prevents two `apply` runs from writing state concurrently. If a run crashes and leaves a lock, `terraform force-unlock <id>` removes it, only after confirming nobody is running.

**Splitting state.** One huge state for everything is slow and risky (every plan touches everything). Split by lifecycle and blast radius: `network`, `eks`, `data` (RDS), `app-iam`, per environment. Share values across states with outputs read through `terraform_remote_state` or, better, data sources and SSM parameters.

**Changing state safely**

| Need | Tool |
|---|---|
| Bring an existing resource under Terraform | `import` block (plan-able) or `terraform import` |
| Rename or move a resource address in code | `moved { from = ... to = ... }` block |
| Stop managing without deleting | `removed` block (Terraform 1.7+) or `terraform state rm` |
| Inspect | `terraform state list`, `terraform state show <addr>` |
| Re-sync attributes after drift | `terraform apply -refresh-only` |

Prefer declarative blocks (`import`, `moved`, `removed`) in code: they appear in plans and pull requests, unlike CLI state commands.

## 3. Worked Example

ShipIt's backend configuration for the `data` stack in prod:

```hcl
terraform {
  backend "s3" {
    bucket       = "shipit-terraform-state-111122223333"
    key          = "prod/data/terraform.tfstate"
    region       = "eu-west-1"
    encrypt      = true
    use_lockfile = true
  }
}
```

The RDS database was created by hand before Terraform. Bring it under Terraform with an `import` block:

```hcl
import {
  to = aws_db_instance.shipit
  id = "shipit-prod"
}

resource "aws_db_instance" "shipit" {
  identifier          = "shipit-prod"
  engine              = "postgres"
  instance_class      = "db.t4g.medium"
  allocated_storage   = 50
  username            = "shipit"
  manage_master_user_password = true
  skip_final_snapshot = false
  deletion_protection = true
}
```

If the database had instead already been in state under an old address such as `aws_db_instance.legacy_db`, you would not import it but rename it in code with a `moved` block:

```hcl
moved {
  from = aws_db_instance.legacy_db
  to   = aws_db_instance.shipit
}
```

Import workflow:
1. `terraform plan` shows `aws_db_instance.shipit: Preparing import... Plan: 1 to import, 0 to add, 0 to change, 0 to destroy` if the code matches reality. If it shows changes, adjust the code until it matches, so the import does not modify production. `terraform plan -generate-config-out=generated.tf` can write a first draft of the resource block for you.
2. Apply: the state now maps `aws_db_instance.shipit` to the real `shipit-prod` instance.
3. The S3 bucket has versioning, so a corrupted state can be restored from an older object version.

`manage_master_user_password = true` lets RDS store the password in Secrets Manager, so it never appears in Terraform state.

## 4. Pitfalls

- **State committed to Git.** It contains secrets and causes merge conflicts. Fix: remote backend, `*.tfstate` in `.gitignore`.
- **No locking.** Concurrent applies corrupt state. Fix: a backend with locking.
- **Renaming a resource without `moved`.** Terraform destroys the old and creates a new one. Fix: a `moved` block.
- **Force-unlocking while another apply runs.** Fix: confirm the other run is dead first.
- **One state for every environment and layer.** Slow plans and a big blast radius. Fix: split per environment and per layer.

## 5. Try It

1. Configure an S3 backend for a sandbox project, run `apply` from two terminals at once, and observe the lock error.
2. You refactor `aws_s3_bucket.invoices` into `module.storage.aws_s3_bucket.this["invoices"]`. What do you add to avoid re-creating the bucket?

<details><summary>Answer</summary>
1. The second run fails with an "Error acquiring the state lock" message showing who holds the lock.
2. `moved { from = aws_s3_bucket.invoices  to = module.storage.aws_s3_bucket.this["invoices"] }`.
</details>

## 6. Recall

Q: What is Terraform state?
A: A record mapping each resource address in code to the real infrastructure object, with its attributes and dependencies.

Q: Why must state be stored remotely with locking for teams?
A: So everyone shares one source of truth and concurrent applies cannot corrupt it.

Q: What does a `moved` block do?
A: Tells Terraform a resource changed address in code, so it updates state instead of destroying and re-creating.

Q: Why is state sensitive?
A: It can contain secrets such as passwords and keys in plain text, so the backend must be encrypted and access-controlled.

@@ 2 | MODULE | Terraform at scale | Modules and environments, ShipIt's AWS stack, and running Terraform safely from CI | SHOULD
# Terraform at scale

A single folder of `.tf` files works for one environment and one person. Teams need reusable modules with clear inputs and outputs, a layout that keeps dev, staging and prod alike without copy-paste, and a pipeline that plans every change on a pull request and applies it with an audit trail. These three topics build ShipIt's real AWS infrastructure (VPC, EKS, RDS, IAM for workloads) from modules and wire Terraform into GitHub Actions with OIDC, policy checks and drift detection.

@@ 3 | TOPIC | Modules and environments | Writing and versioning modules, registry modules, directory-per-environment versus workspaces | MUST
# Modules and environments

## 1. In Simple Words

**Analogy: flat-pack furniture designs.** A furniture company designs a wardrobe once, with options for width and colour. Each customer orders the same design with their options. When the design improves, new orders get version 2; existing customers keep version 1 until they choose to upgrade.

| Furniture | Terraform |
|---|---|
| Wardrobe design with options | Module with input variables |
| Assembly result details (where the hinges are) | Module outputs |
| Customer's order | `module` block with arguments |
| Design version 2 | Module version tag (`?ref=v2.1.0` or registry version) |
| Different houses with the same wardrobe | dev, staging and prod using the same module |

A module is a folder of Terraform code with inputs and outputs. Environments call the same modules with different values, so they stay alike.

## 2. How It Works

**Module sources:** local path (`./modules/rds`), Git (`git::https://github.com/org/tf-modules.git//rds?ref=v1.3.0`), the public registry (`terraform-aws-modules/vpc/aws` with `version`), or a private registry.

**Good module design**
- Small, single purpose (network, database, service IAM), not "the whole platform".
- Typed, validated variables with sensible defaults; few required inputs.
- Outputs for everything a caller may need (IDs, ARNs, endpoints).
- No provider blocks inside reusable modules (callers configure providers).
- Versioned with SemVer tags; a changelog for breaking changes.
- Examples and tests (`terraform test` with `.tftest.hcl` files, or Terratest).

**Public registry modules** such as `terraform-aws-modules/vpc/aws` and `terraform-aws-modules/eks/aws` save enormous effort, but pin versions: major versions rename inputs (verify current version before copying examples).

**Environment layouts**

| Approach | How | Pros | Cons |
|---|---|---|---|
| Directory per environment | `envs/dev`, `envs/staging`, `envs/prod`, each with its own backend key and `tfvars`, calling shared modules | Clear, separate state and permissions, easy to differ when needed | Some duplication of small root files |
| Workspaces | One folder, `terraform workspace select prod` | Little duplication | Same backend and credentials for all envs, easy to apply to the wrong one |
| Wrapper tools (Terragrunt) | DRY configuration across many stacks | Scales to many accounts | Another tool to learn |

Most teams use directory per environment (often also one AWS account per environment) for production systems.

## 3. Worked Example

Layout:

```text
infra/terraform/
  modules/
    rds-postgres/      # variables.tf, main.tf, outputs.tf
  envs/
    staging/main.tf
    prod/main.tf
```

`modules/rds-postgres/variables.tf` (excerpt):

```hcl
variable "name" {
  type = string
}

variable "instance_class" {
  type    = string
  default = "db.t4g.medium"
}

variable "multi_az" {
  type    = bool
  default = false
}

variable "subnet_ids" {
  type = list(string)
}

variable "allowed_security_group_ids" {
  type = list(string)
}

variable "vpc_id" {
  type = string
}
```

`envs/prod/main.tf` calls it with prod values:

```hcl
module "db" {
  source = "../../modules/rds-postgres"

  name                       = "shipit-prod"
  instance_class             = "db.r6g.large"
  multi_az                   = true
  vpc_id                     = module.vpc.vpc_id
  subnet_ids                 = module.vpc.database_subnets
  allowed_security_group_ids = [module.eks.node_security_group_id]
}

output "db_endpoint" {
  value = module.db.endpoint
}
```

`envs/staging/main.tf` calls the same module with `name = "shipit-staging"`, the default `db.t4g.medium` and `multi_az = false`. The two environments differ only in values, so a fix in the module reaches both, staging first. When the module's interface changes, tag `v2.0.0` and upgrade staging, then prod, each in its own pull request. (The `module.vpc` and `module.eks` references come from the next topic.)

## 4. Pitfalls

- **Giant "everything" modules** with dozens of flags. Fix: small composable modules.
- **Unpinned module sources** (`ref=main`). Prod changes when someone merges. Fix: version tags.
- **Workspaces for prod separation.** One mistyped `workspace select` hits prod. Fix: separate directories, backends and credentials.
- **Copy-pasting resources between environments.** Drift. Fix: modules with variables.
- **Provider blocks inside child modules.** Hard to reuse and impossible to remove cleanly. Fix: providers only in root modules.

## 5. Try It

1. Create the `rds-postgres` module's `outputs.tf` exposing `endpoint`, `port` and `security_group_id`.
2. Why might a team prefer one AWS account per environment in addition to separate Terraform directories?

<details><summary>Answer</summary>
1. `output "endpoint" { value = aws_db_instance.this.address }`, `output "port" { value = aws_db_instance.this.port }`, `output "security_group_id" { value = aws_security_group.db.id }` (matching your resource names).
2. Accounts are a hard boundary for IAM, quotas, billing and blast radius; a mistake in dev credentials cannot touch prod.
</details>

## 6. Recall

Q: What is a Terraform module?
A: A folder of Terraform code with input variables and outputs that can be called repeatedly with different values.

Q: Why pin module versions?
A: So changes to a shared module reach each environment only when you deliberately upgrade it.

Q: Why do many teams prefer directories per environment over workspaces?
A: Separate directories give separate state, backends and credentials, making it much harder to change the wrong environment.

Q: Should reusable modules contain provider blocks?
A: No; root modules configure providers and pass them in, which keeps modules reusable.

@@ 3 | TOPIC | ShipIt infrastructure on AWS | VPC, EKS, RDS Postgres, security groups and IAM for workloads, wired together with Terraform | SHOULD
# ShipIt infrastructure on AWS

## 1. In Simple Words

**Analogy: building a secure office park.** First the land, roads and gates (VPC, subnets, NAT). Then the office building where staff work (EKS cluster and nodes). Then the vault in the basement that only certain staff may enter (RDS in private subnets with a security group allowing only the cluster). Badges are issued per job (IAM roles for service accounts).

| Office park | AWS for ShipIt |
|---|---|
| Land, internal roads, gates | VPC, public and private subnets, NAT gateway |
| Reception facing the street | Public subnets with the load balancer |
| Office building | EKS cluster with managed node groups |
| Basement vault | RDS Postgres in database subnets |
| Vault door rule | Security group: port 5432 only from EKS nodes or Pods |
| Job badges | IAM roles linked to Kubernetes ServiceAccounts |

The stack mirrors what you studied for AWS SAA: a three-tier layout with private compute and data, now written as code.

## 2. How It Works

**Network.** One VPC (`10.20.0.0/16`) across three availability zones, with three subnet tiers: public (load balancers, NAT gateways), private (EKS nodes and Pods), and database (RDS, no route to the internet). Cost trade-off: one NAT gateway per AZ is resilient but costs more than a single shared one; staging often uses a single NAT.

**EKS.** A managed control plane plus managed node groups (or Karpenter, or EKS Auto Mode; verify current offerings). Add-ons: VPC CNI, CoreDNS, kube-proxy, EBS CSI driver, plus the AWS Load Balancer Controller via Helm. Access for humans and CI is through EKS access entries mapped to IAM roles.

**RDS.** PostgreSQL in database subnets, Multi-AZ in prod, encrypted storage, automated backups, deletion protection, and the master password managed in Secrets Manager. ShipIt connects with an app user whose credentials are synced into Kubernetes by External Secrets (Phase 10).

**Security groups.** The DB security group allows TCP 5432 only from the EKS node security group (or from specific Pod security groups if you use security groups for Pods).

**Workload IAM.** ShipIt's ServiceAccount gets an IAM role (IRSA or EKS Pod Identity, Phase 5) allowing `s3:PutObject` on the invoices bucket and `secretsmanager:GetSecretValue` for its own secret, nothing more.

**Layering states:** `network` → `eks` → `data` → `app-iam`, each a separate root module and state, applied in that order. Changes to the app's IAM do not risk the network.

## 3. Worked Example

The network layer with the community VPC module, and the database security group in the data layer (input names are for recent module versions; verify current version):

```hcl
data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  azs = slice(data.aws_availability_zones.available.names, 0, 3)
}

module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "~> 6.0" # verify current version

  name = "shipit-prod"
  cidr = "10.20.0.0/16"
  azs  = local.azs

  public_subnets   = [for i in range(3) : cidrsubnet("10.20.0.0/16", 8, i)]
  private_subnets  = [for i in range(3) : cidrsubnet("10.20.0.0/16", 4, i + 1)]
  database_subnets = [for i in range(3) : cidrsubnet("10.20.0.0/16", 8, i + 200)]

  enable_nat_gateway     = true
  one_nat_gateway_per_az = true

  public_subnet_tags  = { "kubernetes.io/role/elb" = "1" }
  private_subnet_tags = { "kubernetes.io/role/internal-elb" = "1" }
}

resource "aws_security_group" "db" {
  name        = "shipit-prod-db"
  description = "Postgres access from EKS nodes only"
  vpc_id      = module.vpc.vpc_id
}

resource "aws_vpc_security_group_ingress_rule" "db_from_nodes" {
  security_group_id            = aws_security_group.db.id
  referenced_security_group_id = var.eks_node_security_group_id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}
```

Working out the subnets with `cidrsubnet`:

| Tier | Expression | Result |
|---|---|---|
| Public | `cidrsubnet("10.20.0.0/16", 8, 0..2)` | `10.20.0.0/24`, `10.20.1.0/24`, `10.20.2.0/24` (256 addresses each) |
| Private | `cidrsubnet("10.20.0.0/16", 4, 1..3)` | `10.20.16.0/20`, `10.20.32.0/20`, `10.20.48.0/20` (4,096 addresses each) |
| Database | `cidrsubnet("10.20.0.0/16", 8, 200..202)` | `10.20.200.0/24`, `10.20.201.0/24`, `10.20.202.0/24` |

The private subnets are large (`/20`) on purpose: with the AWS VPC CNI every Pod gets a VPC IP address, so a busy cluster consumes addresses quickly. The subnet tags let the AWS Load Balancer Controller discover where to place public and internal load balancers. The DB rule references the node security group rather than CIDR ranges, so it follows nodes as they scale.

## 4. Pitfalls

- **Small private subnets with the VPC CNI.** Pods fail with IP exhaustion. Fix: large private subnets, prefix delegation, or secondary CIDRs.
- **RDS in public subnets "for convenience".** Fix: database subnets with no internet route; connect through a bastion, SSM or `kubectl port-forward` to a proxy Pod.
- **One NAT gateway in prod.** An AZ outage cuts egress for the other AZs. Fix: one per AZ in prod; accept a single NAT in dev.
- **Node IAM roles with broad permissions used by all Pods.** Fix: IRSA or Pod Identity per workload.
- **Everything in one state.** Fix: network, cluster, data and IAM layers.

## 5. Try It

1. Compute `cidrsubnet("10.20.0.0/16", 4, 4)`. How many addresses does it hold?
2. Why do the public subnets carry the tag `kubernetes.io/role/elb = 1`?

<details><summary>Answer</summary>
1. `10.20.64.0/20`, with 4,096 addresses (AWS reserves 5 per subnet, so 4,091 usable).
2. The AWS Load Balancer Controller uses that tag to discover which subnets to place internet-facing load balancers in.
</details>

## 6. Recall

Q: What are the three subnet tiers in ShipIt's VPC?
A: Public (load balancers and NAT), private (EKS nodes and Pods), and database (RDS with no internet route).

Q: Why are EKS private subnets sized generously?
A: With the AWS VPC CNI, every Pod uses a VPC IP address, so small subnets run out of IPs.

Q: How should the RDS security group allow access from the cluster?
A: With an ingress rule on port 5432 that references the EKS node (or Pod) security group rather than CIDR ranges.

Q: Why split infrastructure into network, cluster, data and IAM states?
A: Each layer changes at a different pace, and splitting limits the blast radius and speeds up plans.

@@ 3 | TOPIC | Terraform in CI: plan on PR, policy and drift | GitHub Actions with OIDC, plan comments, apply on merge, policy as code, and scheduled drift detection | SHOULD
# Terraform in CI: plan on PR, policy and drift

## 1. In Simple Words

**Analogy: a building permit office.** Every proposed change is submitted with drawings (plan), checked against building codes automatically (policy), approved by an inspector (review), and only then built, by the official contractor (pipeline), not by whoever owns a hammer. Inspectors also drive by regularly to spot unpermitted extensions (drift detection).

| Permit office | Terraform pipeline |
|---|---|
| Drawings with the application | `terraform plan` posted on the pull request |
| Building code check | Policy as code: Checkov, tfsec/Trivy, OPA/Conftest, Sentinel |
| Inspector's approval | Pull request review |
| Official contractor | CI job with an IAM role applying after merge |
| Drive-by inspections | Scheduled `plan` that alerts on drift |

The pipeline becomes the only identity allowed to change infrastructure, and every change has a reviewed plan.

## 2. How It Works

**Flow**
1. Pull request touching `infra/terraform/envs/staging/**` → job runs `fmt -check`, `validate`, security scan, `plan`, and posts the plan summary as a PR comment.
2. Reviewers read the plan, not only the code.
3. Merge → the apply job runs for that directory, ideally using the exact plan file from step 1 (saved as an artifact) or a fresh plan if the base moved.
4. Prod applies go through a GitHub environment with required reviewers.

**Credentials:** OIDC to AWS (as in Phase 7) with two roles: a **plan role** with read-only access (plus state read and lock), assumable from pull requests, and an **apply role** with write access, assumable only from `main` in the `production` environment.

**Policy as code**

| Tool | Checks |
|---|---|
| Checkov, Trivy (formerly tfsec) | Misconfigurations: public S3, unencrypted RDS, open security groups |
| OPA / Conftest on `terraform show -json` | Organisation rules: allowed instance types, mandatory tags |
| Sentinel (HCP Terraform) | Same idea, integrated in the platform |
| Infracost | Cost difference of the plan |

**Drift detection.** A scheduled workflow runs `terraform plan -detailed-exitcode` per stack. Exit code 0 = no changes, 2 = changes (drift), 1 = error. Exit 2 opens an issue or alerts the channel.

**Alternatives:** HCP Terraform, Atlantis (PR-comment-driven `atlantis plan` / `apply`), Spacelift and env0 provide this workflow as a product.

## 3. Worked Example

Workflow for the staging stack (action versions are examples; verify current version):

```yaml
name: terraform-staging

on:
  pull_request:
    paths: ["infra/terraform/envs/staging/**", "infra/terraform/modules/**"]
  push:
    branches: [main]
    paths: ["infra/terraform/envs/staging/**", "infra/terraform/modules/**"]

permissions:
  contents: read
  id-token: write
  pull-requests: write

defaults:
  run:
    shell: bash
    working-directory: infra/terraform/envs/staging

jobs:
  plan:
    if: github.event_name == 'pull_request'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: hashicorp/setup-terraform@v3
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::111122223333:role/shipit-tf-plan
          aws-region: eu-west-1
      - run: terraform fmt -check -recursive
      - run: terraform init -input=false
      - run: terraform validate
      - name: Security scan
        run: docker run --rm -v "$PWD:/src" bridgecrew/checkov -d /src --quiet
      - name: Plan
        run: terraform plan -input=false -no-color -out=tfplan | tee plan.txt
      - name: Comment plan summary
        env:
          GH_TOKEN: ${{ github.token }}
        run: |
          {
            echo '### Terraform plan (staging)'
            echo '~~~'
            grep -E '^(Plan:|No changes)' plan.txt || true
            echo '~~~'
          } > comment.md
          gh pr comment ${{ github.event.pull_request.number }} --body-file comment.md

  apply:
    if: github.event_name == 'push'
    runs-on: ubuntu-latest
    environment: staging
    concurrency: terraform-staging
    steps:
      - uses: actions/checkout@v4
      - uses: hashicorp/setup-terraform@v3
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::111122223333:role/shipit-tf-apply
          aws-region: eu-west-1
      - run: terraform init -input=false
      - run: terraform apply -input=false -auto-approve
```

What this achieves:
- PRs get a comment such as `Plan: 2 to add, 1 to change, 0 to destroy.` The plan role cannot change anything, even if a malicious PR edits the workflow, because the trust policy of `shipit-tf-apply` only allows `main` in the `staging` environment.
- `| tee` would normally hide a failing plan's exit code. Setting `shell: bash` explicitly makes Actions run steps with `bash -eo pipefail`, so a failed plan still fails the step (without an explicit shell, Linux steps run `bash -e` without pipefail).
- `concurrency` ensures only one apply runs at a time (state locking would also stop a second one).
- The apply re-plans after merge for simplicity; stricter setups apply the saved PR plan artifact.

A nightly drift check is the same plan job on `schedule` with `terraform plan -detailed-exitcode`, alerting on exit code 2.

## 4. Pitfalls

- **One all-powerful role for plan and apply.** Any PR can change infrastructure. Fix: separate read-only plan role and protected apply role.
- **Reviewing code but not the plan.** A harmless-looking change can force replacement. Fix: show the plan in the PR and require reading it.
- **Applying a stale plan after other merges.** Fix: re-plan before apply, or apply only plans made against the current base.
- **Secrets in plan output.** Fix: mark variables `sensitive`, avoid printing full plans publicly.
- **Ignoring drift alerts.** Fix: decide each time: import the change into code, or let Terraform revert it.

## 5. Try It

1. Write the drift detection step so the job fails only on exit code 1 and reports drift on exit code 2.
2. Why can the plan job use `pull_request` safely while the apply role is restricted to `main`?

<details><summary>Answer</summary>
1. `set +e; terraform plan -detailed-exitcode -input=false; code=$?; set -e; if [ $code -eq 1 ]; then exit 1; elif [ $code -eq 2 ]; then echo "drift=true" >> "$GITHUB_OUTPUT"; fi`, then a following step creates an issue when `drift == 'true'`.
2. The plan role only has read access, so even untrusted PR code cannot modify infrastructure; write access needs the apply role, whose OIDC trust condition only matches `main` and the protected environment.
</details>

## 6. Recall

Q: What is "plan on PR, apply on merge"?
A: Every pull request shows a Terraform plan for review, and the pipeline applies the change only after the PR is merged.

Q: Why use separate IAM roles for plan and apply?
A: Pull requests can run untrusted code, so they get read-only access; write access is limited to the protected main branch or environment.

Q: How does `terraform plan -detailed-exitcode` signal drift?
A: Exit code 0 means no changes, 2 means changes (drift), and 1 means an error.

Q: Name two kinds of policy checks for Terraform in CI.
A: Misconfiguration scanners such as Checkov or Trivy, and custom rules with OPA/Conftest or Sentinel (plus cost checks with Infracost).
