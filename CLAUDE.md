# Claude Code Instructions — donation-genie-poc

## Read These First
Before making any changes, read the authoritative docs:
- `docs/spec.md` — architecture, tech stack, API requirements, cost constraints
- `docs/instructions.md` — full deployment guide and debugging steps
- `docs/agent.md` — coding standards, security rules, database conventions

---

## Project Summary
Spring Boot 3.3.x REST API (Java 21) deployed to AWS ECS Fargate via AWS CDK (Java).
- `backend/` — Spring Boot application
- `infra/` — AWS CDK infrastructure stack
- `docs/` — authoritative spec, instructions, and agent rules

## Non-Negotiable Rules

### Code
- All endpoints under `/api/v1`
- Health check always at `/actuator/health`
- App always runs on port 8080
- Java 21, Spring Boot 3.3.x only

### Database
- Local: H2 in-memory (default profile, no config needed)
- AWS: RDS PostgreSQL 15 via `application-aws.properties` (profile `aws`)
- `DB_USERNAME` / `DB_PASSWORD` always from Secrets Manager — never plain env vars

### Infrastructure
- Fargate: 512 CPU / 1024MB / `desiredCount=1` — do not change for POC
- CloudWatch retention: `ONE_WEEK`
- CDK always outputs ALB URL
- `ContainerImage.fromAsset("../backend")` — no manual ECR steps

### Security
- No hardcoded credentials anywhere
- RDS in private subnet, never publicly accessible
- Fargate only reachable via ALB

## When the Spec Changes
Update `docs/spec.md` first, then implement. Keep `docs/` as the single source of truth.
