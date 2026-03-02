# GitHub Copilot Instructions — donation-genie-poc

## Reference Docs
The following files are the authoritative source of truth for this project.
Read them before making any changes:
- `docs/spec.md` — architecture, tech stack, API requirements, cost constraints
- `docs/instructions.md` — full deployment guide and debugging steps
- `docs/agent.md` — coding standards, security rules, database conventions

---

## Project Summary
Spring Boot 3.3.x REST API (Java 21) deployed to AWS ECS Fargate via AWS CDK (Java).
- `backend/` — Spring Boot application
- `infra/` — AWS CDK infrastructure stack
- `docs/` — authoritative spec, instructions, and agent rules

---

## Non-Negotiable Rules

### Code
- All endpoints must be under `/api/v1`
- Health check must always be at `/actuator/health`
- App always runs on port 8080
- Java 21 and Spring Boot 3.3.x only — do not suggest upgrades or alternatives

### Database
- Local development uses H2 in-memory (default Spring profile — no config changes needed)
- AWS uses RDS PostgreSQL 15 via `application-aws.properties` (activated by profile `aws`)
- `DB_USERNAME` and `DB_PASSWORD` must always come from AWS Secrets Manager — never as plain environment variables or hardcoded values

### Infrastructure
- Fargate: 512 CPU / 1024MB / `desiredCount=1` — do not change for POC
- CloudWatch log retention: `ONE_WEEK`
- CDK stack must always output the ALB URL
- Docker image is built and pushed automatically by CDK via `ContainerImage.fromAsset("../backend")` — no manual ECR steps

### Security
- Never hardcode credentials anywhere in code or config
- RDS must remain in private subnet — never publicly accessible
- Fargate tasks must only be reachable via ALB

---

## When the Spec Changes
Update `docs/spec.md` first, then implement. The `docs/` folder is the single source of truth — code must always reflect what's written there.
