# Distributed Banking Microservices Platform

A fault-tolerant, event-driven banking microservices system built with **Java**, **Spring Boot**, and **Spring Cloud**. The platform implements centralized configuration, service discovery, API gateway routing, OAuth2/JWT security, asynchronous Kafka messaging, Redis caching, and distributed transaction handling across 10 independent services.

---

## Architecture Overview

```text
                        ┌─────────────────────────┐
                        │       API Gateway        │
                        └────────────┬────────────┘
                                     │
         ┌───────────────────────────┼───────────────────────────┐
         ▼                           ▼                           ▼
┌─────────────────┐        ┌───────────────────┐       ┌───────────────────┐
│  Config Server  │        │   Eureka Server   │       │   Auth Service    │
│ (Central Config)│        │(Service Discovery)│       │  (OAuth2 / JWT)   │
└─────────────────┘        └───────────────────┘       └───────────────────┘
                                     │
         ┌───────────────────────────┼───────────────────────────┐
         ▼                           ▼                           ▼
┌─────────────────┐        ┌───────────────────┐       ┌───────────────────┐
│ Account Service │◄──────►│Transaction Service│◄──────►│  Payment Service  │
└─────────────────┘        └─────────┬─────────┘       └─────────┬─────────┘
                                     │                           │
                        ┌────────────┴────────────┐              ▼
                        ▼                         ▼    ┌───────────────────┐
              ┌───────────────────┐     ┌─────────────┐│  Payment Gateway  │
              │  Fraud Detection  │     │Notification ││  (Mock External)  │
              │      Service      │     │   Service   │└───────────────────┘
              └───────────────────┘     └─────────────┘
```

### Repository Structure

* **`Infrastructure/`**
    * **`Config-Server`**: Centralized configuration management serving environment-specific YAML files to all microservices.
    * **`Eureka-Server`**: Service registry enabling dynamic service discovery and load-balanced inter-service communication.
    * **`Api-gateway`**: Single entry point handling request routing, filtering, and JWT validation.
    * **`Payment-gateway`**: Simulated external payment processor integration.
* **`Services/`**
    * **`Auth-Service`**: Dedicated authentication and authorization server issuing JWT access tokens and HttpOnly refresh cookies.
    * **`Account-Service`**: Manages customer bank accounts, balances, and account state updates.
    * **`Transaction-Service`**: Orchestrates fund transfers and ledger entries across accounts.
    * **`Payment-service`**: Handles external payment initiation, status tracking, and saga coordination.
    * **`Fraud-detection-Service`**: Evaluates transaction events in real time to flag suspicious activity.
    * **`Notification-service`**: Consumes domain events asynchronously to dispatch transaction and security alerts.

---

## Tech Stack

* **Core:** Java, Spring Boot, Spring Cloud (Gateway, Netflix Eureka, Config Server), Spring Data JPA / Hibernate
* **Security:** Spring Security, OAuth2 Resource Server, JWT (Bearer tokens & HttpOnly refresh cookies)
* **Messaging & Caching:** Apache Kafka, Redis
* **Database & DevOps:** MySQL, Docker, Docker Compose, Maven

---

## Getting Started

### Prerequisites
* Java 17+ & Maven
* Docker & Docker Compose

### 1. Configure Local Environment Variables
Create a `.env` file in the root directory (ignored by Git):

```env
DB_USERNAME=root
DB_PASSWORD=your_local_mysql_password
```

### 2. Start Infrastructure Containers (MySQL, Redis, Kafka)
```bash
docker-compose up -d
```

### 3. Run Microservices in Startup Order
Start the services using Maven or your IDE in the following sequence so configuration and service registration succeed cleanly:

1. `Infrastructure/Config-Server`
2. `Infrastructure/Eureka-Server`
3. `Infrastructure/Api-gateway` & `Infrastructure/Payment-gateway`
4. `Services/Auth-Service`
5. Remaining domain services (`Account-Service`, `Transaction-Service`, `Payment-service`, `Fraud-detection-Service`, `Notification-service`)