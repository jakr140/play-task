# SMS Phishing Filter Service

## Overview

This project implements a backend solution for a telecommunications operator to filter incoming SMS messages for phishing content. It allows users to opt in or opt out of the service and validates URLs contained in messages against an external Web Risk API.

The solution is designed as a cloud-native, containerized **Modular Monolith**, prioritizing **resilience**, **low latency**, and **observability**.

---

## 🛠 Technology Stack

* **Language:** Java 21 (Records, Pattern Matching, Virtual Threads readiness)
* **Framework:** Spring Boot 3.2+
* **Persistence & Cache:** Redis (key-value store for preferences and caching API responses)
* **API Documentation:** OpenAPI / Swagger UI (`springdoc-openapi`)
* **Observability:** Spring Boot Actuator + Micrometer (Prometheus format)
* **Testing:** JUnit 5, AssertJ, Mockito, **Testcontainers** (Redis integration)
* **Containerization:** Docker (multi-stage build) & Docker Compose

---

## 🏗 Architectural Decisions & Design Patterns

### 1. Resilience: Fail-Open Strategy

The system interacts with an external, potentially unreliable Web Risk API.

* **Decision:** Implement a **Fail-Open** mechanism (resilience pattern).
* **Reasoning:** If the external API times out or throws an error, the system logs the failure but **forwards the SMS**. In a telecom context, blocking legitimate traffic due to a vendor outage is unacceptable.

### 2. Performance: Caching Strategy

External API calls are expensive (latency and cost).

* **Decision:** Redis cache (`@Cacheable`) is applied to URL verification results.
* **Reasoning:** Phishing campaigns often reuse the same URLs across thousands of messages. Caching the verdict significantly reduces external calls and latency.

### 3. Clean Code: Separation of Concerns

* **`WebRiskClient`:** The external API logic is extracted to a separate bean (`WebRiskClient`) to ensure Spring's **AOP proxy** correctly intercepts calls for caching (avoiding the self-invocation anti-pattern).
* **Decision Engine:** Centralized business logic using specific `SmsRequest` / `SmsResponse` records.

### 4. Observability over Custom UI

* **Decision:** Instead of building a custom "Admin Dashboard" HTML page, the system exposes business metrics via **Spring Actuator** (`/actuator/metrics`).
* **Reasoning:** In a real production environment, metrics are consumed by tools like **Prometheus/Grafana**. We track:

    * `sms.received.total`
    * `sms.rejected.phishing`
    * `sms.forwarded.safe`

---

## 🚀 Getting Started

### Prerequisites

* Docker & Docker Compose installed.
* (Optional) Java 21 & Maven for local development.

### Running the Application (Preferred)

The easiest way to run the full stack (App + Redis) is via Docker Compose.

```bash
# 1. Build and start the containers
docker compose up -d --build

# 2. Check logs to ensure startup
docker logs -f sms-filter-app
```

The application will be available at:

* Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
* Actuator Metrics: [http://localhost:8080/actuator/metrics](http://localhost:8080/actuator/metrics)

---

## 🧪 Testing

### Manual Testing (via cURL)

#### 1. Subscribe User (START)

```bash
curl -X POST http://localhost:8080/api/v1/sms \
  -H "Content-Type: application/json" \
  -d '{"sender": "48500100200", "recipient": "SYSTEM", "message": "START"}'
```

#### 2. Send Phishing (Should Be REJECTED)

> Note: The system mocks `.ng` domains as malicious.

```bash
curl -X POST http://localhost:8080/api/v1/sms \
  -H "Content-Type: application/json" \
  -d '{"sender": "Attacker", "recipient": "48500100200", "message": "Login now: http://fake-bank.ng"}'
```

#### 3. Send Safe Message (Should Be FORWARDED)

```bash
curl -X POST http://localhost:8080/api/v1/sms \
  -H "Content-Type: application/json" \
  -d '{"sender": "Mom", "recipient": "48500100200", "message": "Hello there!"}'
```

### Automated Testing

The project includes a robust test suite using Testcontainers to spin up a real Redis instance during integration tests.

```bash
# Run all tests (Unit + Integration)
mvn test
```

---

## 📂 Project Structure

```plaintext
src/main/java/com/telecom/smsfilter
├── controller    # REST endpoints (SmsController)
├── domain        # Java Records (DTOs)
└── service
    ├── DecisionEngine.java           # Core Business Logic & Metrics
    ├── UserPreferenceService.java    # Redis User State (START/STOP)
    ├── PhishingDetectionService.java # Orchestrator for URL checks
    └── WebRiskClient.java            # External API Client with Cache
```
