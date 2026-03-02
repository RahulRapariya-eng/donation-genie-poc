-- PostgreSQL schema — executed automatically on app startup in the "aws" profile
-- Spring Boot picks this up via: spring.sql.init.platform=postgresql

CREATE TABLE IF NOT EXISTS payments (
    id          BIGSERIAL       PRIMARY KEY,
    amount      NUMERIC(19,2),
    status      VARCHAR(50),
    description VARCHAR(255),
    to_account  VARCHAR(255)
);
