# Step-by-Step Deployment Instructions

## Prerequisites
Ensure the following are installed on your machine:
- Java 21 (Amazon Corretto recommended)
- Maven 3.8+
- Docker Desktop
- AWS CLI v2
- AWS CDK CLI (`npm install -g aws-cdk`)
- Node.js 18+ (required for CDK CLI)
- An AWS account with admin access

---

## PHASE 1 — Create Spring Boot Application

### Step 1: Generate Spring Boot Project
Go to https://start.spring.io and configure:
- Project: Maven
- Language: Java
- Spring Boot: 3.3.x
- Group: com.poc
- Artifact: backend
- Java: 21
- Dependencies: Spring Web, Spring Boot Actuator, Spring Data JPA, H2 Database, PostgreSQL Driver

Download and unzip the project.

### Step 2: Create a Test API
Create a simple REST controller at:
`src/main/java/com/poc/backend/controller/HelloController.java`
```java
package com.poc.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class HelloController {

    @GetMapping("/hello")
    public String hello() {
        return "Hello from Spring Boot on Fargate!";
    }
}
```

### Step 3: Create a Sample Entity and Repository
```java
// src/main/java/com/poc/backend/model/Item.java
package com.poc.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
```
```java
// src/main/java/com/poc/backend/repository/ItemRepository.java
package com.poc.backend.repository;

import com.poc.backend.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {}
```
```java
// src/main/java/com/poc/backend/controller/ItemController.java
package com.poc.backend.controller;

import com.poc.backend.model.Item;
import com.poc.backend.repository.ItemRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/items")
public class ItemController {

    private final ItemRepository itemRepository;

    public ItemController(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @GetMapping
    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }

    @PostMapping
    public Item createItem(@RequestBody Item item) {
        return itemRepository.save(Objects.requireNonNull(item));
    }

    @GetMapping("/{id}")
    public Item getItem(@PathVariable Long id) {
        return itemRepository.findById(Objects.requireNonNull(id)).orElseThrow();
    }
}
```

### Step 4: Configure application.properties for H2 (local)
In `src/main/resources/application.properties`:
```properties
server.port=8080
management.endpoints.web.exposure.include=health
management.endpoint.health.show-details=always

# H2 - Local Development
spring.datasource.url=jdbc:h2:mem:pocdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create-drop
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

### Step 5: Create application-aws.properties for RDS
In `src/main/resources/application-aws.properties`:
```properties
# PostgreSQL - AWS RDS
# DB_HOST, DB_PORT, DB_NAME injected as env vars; DB_USERNAME, DB_PASSWORD from Secrets Manager
spring.datasource.url=jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=false
```

### Step 6: Test locally with H2
```bash
mvn spring-boot:run

# Test APIs
curl http://localhost:8080/api/v1/hello
curl http://localhost:8080/api/v1/items
curl -X POST http://localhost:8080/api/v1/items \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Item","description":"My first item"}'

# Access H2 console in browser
open http://localhost:8080/h2-console
# JDBC URL: jdbc:h2:mem:pocdb  |  Username: sa  |  Password: (leave blank)
```

---

## PHASE 2 — Dockerise the Application

### Step 7: Create Dockerfile
In the root of the `backend/` directory create `Dockerfile`:
```dockerfile
# Stage 1 - Build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2 - Run
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

### Step 8: Build and Test Docker Image Locally
```bash
# Build image
docker build -t poc-backend:latest .

# Run locally to test (H2 profile, no DB config needed)
docker run -p 8080:8080 poc-backend:latest

# Test
curl http://localhost:8080/api/v1/hello
curl http://localhost:8080/actuator/health
```

---

## PHASE 3 — AWS Setup

### Step 9: Configure AWS CLI
```bash
aws configure
# Enter your AWS Access Key ID
# Enter your AWS Secret Access Key
# Default region: us-east-1
# Default output format: json
```

---

## PHASE 4 — CDK Infrastructure

### Step 10: Create CDK Project
```bash
mkdir infra && cd infra
cdk init app --language java
```

### Step 11: Add CDK Dependencies
In `pom.xml` add these dependencies:
```xml
<dependency>
  <groupId>software.amazon.awscdk</groupId>
  <artifactId>aws-cdk-lib</artifactId>
  <version>2.150.0</version>
</dependency>
<dependency>
  <groupId>software.constructs</groupId>
  <artifactId>constructs</artifactId>
  <version>10.3.0</version>
</dependency>
```

### Step 12: Write CDK Stack
See `infra/src/main/java/com/poc/infra/PocInfraStack.java`.

The stack provisions:
- VPC (2 AZs)
- RDS PostgreSQL 15 in private subnet — credentials auto-stored in Secrets Manager
- ECS Cluster
- CloudWatch Log Group
- Fargate Service + ALB — image built and pushed by CDK via `ContainerImage.fromAsset`
- Security group: Fargate → RDS on port 5432
- Env vars (`DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_PROFILES_ACTIVE=aws`) and secrets (`DB_USERNAME`, `DB_PASSWORD`) injected into Fargate task

### Step 13: Bootstrap and Deploy CDK
```bash
# Bootstrap CDK in your AWS account (only needed once per account/region)
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
cdk bootstrap aws://$ACCOUNT_ID/us-east-1

# Synthesise CloudFormation template to verify
cdk synth

# Deploy — CDK builds the Docker image and pushes to ECR automatically
# Docker must be running
cdk deploy
```

After deploy completes, CDK will output your ALB URL and RDS endpoint.

### Step 14: Test Your Deployment
```bash
# Replace with your actual ALB URL from CDK output
ALB_URL=http://your-alb-url.us-east-1.elb.amazonaws.com

curl $ALB_URL/api/v1/hello
curl $ALB_URL/actuator/health
curl $ALB_URL/api/v1/items
curl -X POST $ALB_URL/api/v1/items \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Item","description":"Testing RDS on AWS"}'
```

---

## PHASE 5 — Verify Logs

### Step 15: Check CloudWatch Logs
```bash
aws logs tail /ecs/poc-backend --follow --region us-east-1
```

Or go to: AWS Console → CloudWatch → Log Groups → `/ecs/poc-backend`

---

## Updating Your Deployment
When you make changes to your Spring Boot app, CDK detects the changed Docker context and rebuilds automatically:
```bash
cd infra
cdk deploy
```

---

## Debugging Database Issues
If Fargate cannot connect to RDS:
1. Check Security Group — port 5432 must be open from Fargate SG
2. Check environment variables `DB_HOST`, `DB_PORT`, `DB_NAME` in task definition
3. Check Secrets Manager has correct `username`/`password`
4. Check CloudWatch logs for connection refused or timeout errors
5. Verify RDS instance is in `Available` state in console

```bash
# Check RDS status
aws rds describe-db-instances --region us-east-1

# List secrets (without revealing values)
aws secretsmanager list-secrets --region us-east-1
```

---

## Teardown (when POC is done)
```bash
cd infra
cdk destroy
```

CDK destroys all resources including the ECR repo, RDS instance, Secrets Manager secret, VPC, and ALB.
