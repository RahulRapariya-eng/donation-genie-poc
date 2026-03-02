-- PostgreSQL schema — executed automatically on app startup in the "aws" profile
-- Spring Boot picks this up via: spring.sql.init.platform=postgresql

CREATE TABLE IF NOT EXISTS items (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(255),
    description VARCHAR(255)
);
