# Backend Infrastructure Spec — Spring Boot on AWS Fargate

## Project Overview
A POC backend built with Spring Boot, containerised with Docker,
and deployed to AWS ECS Fargate using AWS CDK (Java).

## Tech Stack
- **Language:** Java 21
- **Framework:** Spring Boot 3.x
- **Containerisation:** Docker
- **Container Registry:** AWS ECR
- **Compute:** AWS ECS Fargate
- **Load Balancer:** AWS Application Load Balancer (ALB)
- **Database (local):** H2 in-memory
- **Database (AWS):** AWS RDS PostgreSQL 15
- **Secrets:** AWS Secrets Manager
- **Infrastructure as Code:** AWS CDK (Java)
- **Region:** us-east-1

## Architecture

```
[GitHub Repo]
     |
[Local Build - Maven]
     |
[Docker Image]
     |
[AWS ECR Repository]
     |
[ECS Fargate Service]
     |
[Application Load Balancer]
     |
[Public Internet]
```

## Infrastructure Components
1. **VPC** — Default or new VPC with public/private subnets
2. **ECR Repository** — Stores Docker images (CDK-managed via `fromAsset`)
3. **ECS Cluster** — Logical grouping of Fargate tasks
4. **Task Definition** — CPU: 512, Memory: 1024MB
5. **Fargate Service** — Runs 1 task for POC (scalable later)
6. **Application Load Balancer** — Public facing, port 80
7. **Security Groups** — ALB open on port 80; Fargate only from ALB; RDS only from Fargate on port 5432
8. **IAM Roles** — ECS task execution role with ECR pull permissions
9. **CloudWatch Log Group** — For application logs
10. **RDS PostgreSQL** — Private subnet, not publicly accessible
11. **Secrets Manager** — Stores RDS credentials, injected into Fargate at runtime

## Database

### Local Development
- **H2 in-memory database**
- Auto-configured by Spring Boot (default profile)
- Console accessible at: http://localhost:8080/h2-console
- No setup required

### AWS (POC Environment)
- **AWS RDS PostgreSQL 15**
- Instance type: db.t3.micro (cheapest, free tier eligible)
- Storage: 20GB GP2
- Single AZ (no multi-AZ for POC)
- Not publicly accessible (only reachable from Fargate via Security Group)
- Credentials stored in AWS Secrets Manager
- Spring profile `aws` activates RDS configuration

## API Requirements
- Health check endpoint: GET /actuator/health
- Base path: /api/v1
- Port: 8080

### Endpoints
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/hello` | Test endpoint |
| GET | `/api/v1/items` | List all items |
| POST | `/api/v1/items` | Create an item |
| GET | `/api/v1/items/{id}` | Get item by ID |
| GET | `/actuator/health` | Health check |

## Cost Estimate (us-east-1, POC)
- Fargate (0.25 vCPU, 0.5GB, 1 task): ~$9/month
- ECR: ~$0.10/GB/month
- ALB: ~$16/month
- RDS db.t3.micro (PostgreSQL): ~$15/month
- Secrets Manager: ~$0.40/month
- CloudWatch: ~$1/month
- **Total: ~$42/month for POC**

> Note: If your AWS account is within free tier, RDS db.t3.micro is free for 12 months (750 hours/month), reducing total to ~$27/month.

## Success Criteria
- Spring Boot app accessible via ALB public URL
- Health check returns 200 OK
- Items API reads/writes to RDS on AWS, H2 locally
- Logs visible in CloudWatch
- Infrastructure deployable with single `cdk deploy` command
