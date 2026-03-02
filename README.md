# donation-genie-poc

A POC backend built with Spring Boot, containerised with Docker, and deployed to AWS ECS Fargate using AWS CDK (Java).

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.x |
| Containerisation | Docker (multi-stage build) |
| Container Registry | AWS ECR (auto-managed by CDK) |
| Compute | AWS ECS Fargate (512 CPU / 1024 MB) |
| Load Balancer | AWS Application Load Balancer |
| Database (local) | H2 in-memory |
| Database (AWS) | RDS PostgreSQL 15 (db.t3.micro, single AZ) |
| Secrets | AWS Secrets Manager |
| Infrastructure as Code | AWS CDK (Java) |
| CI/CD | GitHub Actions |
| Region | us-east-1 |

---

## Project Structure

```
donation-genie-poc/
├── backend/                          # Spring Boot application
│   ├── Dockerfile                    # Multi-stage build (Maven → JRE)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/poc/backend/
│       │   ├── BackendApplication.java
│       │   ├── controller/
│       │   │   ├── HelloController.java
│       │   │   └── ItemController.java
│       │   ├── model/
│       │   │   └── Item.java
│       │   └── repository/
│       │       └── ItemRepository.java
│       └── resources/
│           ├── application.properties         # Local (H2)
│           ├── application-aws.properties     # AWS (PostgreSQL)
│           └── schema-postgresql.sql          # Explicit PostgreSQL schema
├── infra/                            # AWS CDK infrastructure
│   ├── cdk.json
│   ├── pom.xml
│   └── src/main/java/com/poc/infra/
│       ├── PocInfraApp.java
│       └── PocInfraStack.java        # VPC, RDS, ECS, ALB
├── scripts/
│   └── deploy.sh                     # One-command local deployment
├── .github/
│   └── workflows/
│       └── deploy.yml                # GitHub Actions CI/CD
├── docs/
│   ├── spec.md                       # Architecture and API spec
│   ├── instructions.md               # Step-by-step deployment guide
│   └── agent.md                      # Coding standards and debugging rules
└── CLAUDE.md                         # Claude Code context (auto-loaded)
```

---

## API Endpoints

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/hello` | Test endpoint |
| GET | `/api/v1/items` | List all items |
| POST | `/api/v1/items` | Create an item |
| GET | `/api/v1/items/{id}` | Get item by ID |
| GET | `/actuator/health` | Health check (used by ALB) |

---

## Database Schema

```sql
CREATE TABLE IF NOT EXISTS items (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(255),
    description VARCHAR(255)
);
```

- **Local:** Hibernate auto-creates the schema from `@Entity` classes (`ddl-auto=create-drop`)
- **AWS:** `schema-postgresql.sql` runs automatically on startup (`ddl-auto=none`)

---

## Local Development

No Docker or database setup needed — H2 runs in-memory automatically.

**Prerequisites:** Java 21, Maven 3.8+

```bash
cd backend
mvn spring-boot:run
```

**Test endpoints:**
```bash
curl http://localhost:8080/api/v1/hello
curl http://localhost:8080/api/v1/items
curl -X POST http://localhost:8080/api/v1/items \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Item","description":"My first item"}'
curl http://localhost:8080/actuator/health
```

**H2 console** (browser): `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:pocdb`
- Username: `sa` | Password: *(leave blank)*

---

## Deployment

### Prerequisites

- Java 21, Maven 3.8+
- Docker Desktop (must be running)
- AWS CLI v2
- AWS CDK CLI: `npm install -g aws-cdk`
- Node.js 18+
- AWS account configured: `aws configure --profile poc-freetier`

### Option A — Automated script (recommended)

```bash
./scripts/deploy.sh
```

The script checks all prerequisites, validates AWS credentials, runs CDK bootstrap, and deploys. Uses the `poc-freetier` AWS profile by default. Override with:

```bash
AWS_PROFILE=my-other-profile ./scripts/deploy.sh
```

### Option B — Manual commands

```bash
cd infra
export AWS_PROFILE=poc-freetier
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
cdk bootstrap aws://$ACCOUNT_ID/us-east-1
cdk deploy --require-approval never --progress events
```

CDK outputs the ALB URL on completion. First deploy takes **15–25 minutes** (RDS provisioning is the bottleneck).

### Updating after code changes

```bash
./scripts/deploy.sh
# CDK detects changed Docker context, rebuilds and pushes the image automatically
```

---

## CI/CD — GitHub Actions

Every push to `main` triggers an automatic deploy via `.github/workflows/deploy.yml`.

**One-time setup:**
1. Go to GitHub repo → **Settings** → **Secrets and variables** → **Actions**
2. Add `AWS_ACCESS_KEY_ID` — IAM user access key
3. Add `AWS_SECRET_ACCESS_KEY` — IAM user secret key

The IAM user needs `AdministratorAccess` (or scoped CDK/ECS/RDS/ECR/IAM/S3 permissions).

Team members can also trigger a manual deploy from the **Actions** tab → **Deploy to AWS** → **Run workflow**.

---

## Logs

```bash
aws logs tail /ecs/poc-backend --follow --region us-east-1 --profile poc-freetier
```

Or: AWS Console → CloudWatch → Log Groups → `/ecs/poc-backend`

---

## Teardown

```bash
cd infra
export AWS_PROFILE=poc-freetier
cdk destroy
```

Destroys all resources: VPC, RDS, ECS cluster, ALB, ECR repo, Secrets Manager secret, CloudWatch log group.

---

## Cost Estimate (POC)

| Service | Cost |
|---|---|
| Fargate (512 CPU / 1024 MB, 1 task) | ~$9/month |
| ALB | ~$16/month |
| RDS db.t3.micro (PostgreSQL) | ~$15/month |
| ECR | ~$0.10/GB/month |
| Secrets Manager | ~$0.40/month |
| CloudWatch | ~$1/month |
| **Total** | **~$42/month** |

> RDS db.t3.micro is free for 12 months under AWS Free Tier (750 hrs/month).
