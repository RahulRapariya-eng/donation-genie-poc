#!/usr/bin/env bash
set -euo pipefail

# ─── Config ───────────────────────────────────────────────────────────────────
AWS_PROFILE="${AWS_PROFILE:-poc-freetier}"
AWS_REGION="us-east-1"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$SCRIPT_DIR/../infra"

# ─── Helpers ──────────────────────────────────────────────────────────────────
info()  { echo "[INFO]  $*"; }
error() { echo "[ERROR] $*" >&2; exit 1; }

# ─── Prerequisites ────────────────────────────────────────────────────────────
info "Checking prerequisites..."

command -v aws  >/dev/null 2>&1 || error "AWS CLI not found. Install: https://docs.aws.amazon.com/cli/latest/userguide/install-cliv2.html"
command -v cdk  >/dev/null 2>&1 || error "CDK CLI not found. Run: npm install -g aws-cdk"
command -v docker >/dev/null 2>&1 || error "Docker not found. Install Docker Desktop."
command -v mvn  >/dev/null 2>&1 || error "Maven not found. Install Java 21 + Maven 3.8+."

# Docker must be running (CDK needs it to build the image)
docker info >/dev/null 2>&1 || error "Docker is not running. Start Docker Desktop and retry."

# ─── AWS Credentials ──────────────────────────────────────────────────────────
export AWS_PROFILE
info "Using AWS profile: $AWS_PROFILE"

ACCOUNT_ID=$(aws sts get-caller-identity \
  --query Account --output text \
  --region "$AWS_REGION" 2>/dev/null) \
  || error "AWS credentials invalid or expired for profile '$AWS_PROFILE'. Re-run: aws configure --profile $AWS_PROFILE"

info "AWS account: $ACCOUNT_ID | Region: $AWS_REGION"

# ─── CDK Bootstrap (idempotent — safe to run on every deploy) ─────────────────
info "Bootstrapping CDK (safe to re-run)..."
cd "$INFRA_DIR"
cdk bootstrap "aws://$ACCOUNT_ID/$AWS_REGION"

# ─── Deploy ───────────────────────────────────────────────────────────────────
info "Deploying CDK stack (this takes ~15-25 min on first run)..."
cdk deploy --require-approval never --progress events

info "Deploy complete. ALB URL is shown in the Outputs above."
