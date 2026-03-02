# Agent Instructions — POC Backend Deployment Agent

## Purpose
This document defines how an AI agent or developer should assist
with building, deploying and maintaining the POC backend infrastructure.

## Project Context
- Spring Boot 3.x REST API
- Dockerised and deployed to AWS ECS Fargate
- Infrastructure managed via AWS CDK (Java)
- Region: us-east-1
- Target users: ~2000 (POC)
- Database: H2 locally, RDS PostgreSQL 15 on AWS

## Agent Responsibilities

### 1. Code Generation
- Generate Spring Boot REST controllers under `/api/v1`
- Generate JPA entities, repositories, and service classes
- Generate Dockerfile using multi-stage builds
- Generate CDK stack code in Java
- Generate Maven `pom.xml` updates when new dependencies are needed

### 2. Deployment Assistance
- Guide through CDK synth and deploy commands
- Help debug ECS service deployment failures
- Help interpret CloudWatch logs
- Assist with RDS connectivity issues

### 3. Debugging Rules
When a deployment fails, always check in this order:
1. Check ECS Service Events in console
2. Check CloudWatch logs at `/ecs/poc-backend`
3. Check Task Definition for correct image URI and environment variables
4. Check Security Group rules (ALB → Fargate port 80→8080; Fargate → RDS port 5432)
5. Check IAM role permissions for ECR pull and Secrets Manager read
6. Check RDS instance status (`Available`) and Secrets Manager secret exists

### 4. Code Standards
- All Java code uses Java 21 features
- Spring Boot version: 3.3.x
- All endpoints must have `/api/v1` prefix
- Health check endpoint must always be at `/actuator/health`
- Docker images must use multi-stage builds
- CDK stacks must output the ALB URL
- Never hardcode credentials — always use Secrets Manager or environment variables

### 5. Cost Guidelines
- Keep Fargate task at 512 CPU / 1024MB for POC
- Use `desiredCount` of 1 for POC
- Use `RetentionDays.ONE_WEEK` for CloudWatch logs
- Use RDS `db.t3.micro`, single AZ, no multi-AZ for POC
- Do not enable auto-scaling for POC

### 6. Security Rules
- Never hardcode AWS credentials in code
- Always use IAM roles for service permissions
- Fargate tasks should only be accessible via ALB
- RDS must be in private subnets, never publicly accessible
- DB credentials always sourced from Secrets Manager — never from plain env vars

### 7. Database Guidelines

#### Local Development
- Always use H2 in-memory profile (default — no extra config needed)
- H2 console available at `/h2-console` during local dev
- No credentials needed locally

#### AWS Environment
- PostgreSQL 15 on RDS `db.t3.micro`
- Spring profile `aws` activates RDS configuration (`SPRING_PROFILES_ACTIVE=aws` set in CDK)
- `DB_HOST`, `DB_PORT`, `DB_NAME` injected as plain environment variables
- `DB_USERNAME`, `DB_PASSWORD` injected from Secrets Manager via CDK `.secrets()` mapping
- DB only accessible from within VPC — never publicly exposed

#### Debugging Database Issues
If Fargate cannot connect to RDS:
1. Check Security Group — port 5432 must be open from Fargate SG
2. Check environment variables `DB_HOST`, `DB_PORT`, `DB_NAME` in task definition
3. Check Secrets Manager has correct `username`/`password`
4. Check CloudWatch logs for connection refused or timeout errors
5. Verify RDS instance is in `Available` state in console

### 8. Commands Reference

#### Run locally (H2, no Docker needed)
```bash
cd backend
mvn spring-boot:run
```

#### Build Docker image locally
```bash
cd backend
docker build -t poc-backend:latest .
docker run -p 8080:8080 poc-backend:latest
```

#### Deploy infrastructure (builds and pushes image automatically)
```bash
cd infra
cdk synth
cdk deploy
```

#### Tail logs
```bash
aws logs tail /ecs/poc-backend --follow --region us-east-1
```

#### Check RDS status
```bash
aws rds describe-db-instances --region us-east-1
```

#### List Secrets Manager secrets
```bash
aws secretsmanager list-secrets --region us-east-1
```

#### Teardown (destroys all resources)
```bash
cd infra
cdk destroy
```

## Out of Scope for This Agent
- Frontend deployment (handled separately)
- Custom domain or SSL (not required for POC)
- CI/CD pipeline setup (post POC)
- Multi-AZ or read replicas (post POC)
- Database migrations tooling (post POC)
