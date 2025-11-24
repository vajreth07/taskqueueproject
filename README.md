# Nurix Distributed Task Queue

A robust, distributed task queue system built with Java (Spring Boot) and React, featuring real-time updates via WebSockets.

## Features

- **Distributed Job Processing**: Workers poll, lease, and process jobs with retry logic and Dead Letter Queue (DLQ) support.
- **Real-time Dashboard**: React-based UI with live updates using STOMP over WebSockets.
- **Reliability**: Idempotent job submission and persistent storage (H2).
- **Rate Limiting**: Per-user rate limiting to prevent abuse.
- **Observability**: `/api/stats` endpoint for monitoring system health.

## Technology Stack

- **Backend**: Java 17, Spring Boot 3.4.0
- **Frontend**: React 18, Framer Motion, SockJS, StompJS (CDN-based)
- **Database**: H2 (File-based)
- **Build Tool**: Maven Wrapper (`./mvnw`)

## Getting Started

1.  **Start the Application**:
    ```bash
    ./mvnw spring-boot:run
    ```
2.  **Access the Dashboard**:
    Open `http://localhost:8080` in your browser.

## Design Trade-offs

During the development of this prototype, several architectural decisions were made to balance complexity, speed, and environment constraints:

### 1. Database: H2 vs. PostgreSQL/MySQL
- **Decision**: Used H2 in file-based mode.
- **Reasoning**: Zero-configuration setup ideal for a self-contained prototype. No need for external database containers.
- **Trade-off**: H2 is not suitable for high-concurrency production environments. A production deployment would switch to PostgreSQL for better locking mechanisms and scalability.

### 2. Rate Limiting: In-Memory vs. Redis
- **Decision**: Implemented `RateLimiterService` using `ConcurrentHashMap`.
- **Reasoning**: Avoided introducing an external dependency like Redis to keep the architecture simple.
- **Trade-off**: Rate limits are local to each application instance. In a distributed environment with multiple API nodes, a centralized store (Redis) would be required to enforce global limits.

### 3. Frontend: CDN vs. Build Pipeline
- **Decision**: Loaded React and libraries via CDN in `index.html`.
- **Reasoning**: The environment lacked `npm`/`node`, preventing a standard build pipeline (Vite/Webpack).
- **Trade-off**: No tree-shaking, minification, or advanced bundling. Initial load time is higher due to unoptimized assets, and developer experience is limited (no hot module replacement).

## Conceptual Auto-scaling Strategy

To scale this system for high throughput in a production environment, we would adopt the following strategy:

### Architecture
- **Decoupling**: The API (Producer) and Worker (Consumer) logic should be split into separate microservices or deployment units.
- **Containerization**: Both components would be containerized using Docker.

### Scaling Mechanism
We would use **Kubernetes (K8s)** with **KEDA (Kubernetes Event-driven Autoscaling)**.

1.  **Metric**: **Queue Depth** (Lag). This is the number of jobs in `PENDING` status.
2.  **Trigger**: KEDA monitors the database (or a message broker like RabbitMQ/Kafka if migrated) for the queue depth.
3.  **Scaling Rule**:
    - If `Pending Jobs > Threshold` (e.g., 50), KEDA instructs the Kubernetes HPA to scale up the **Worker Deployment**.
    - If `Pending Jobs` decreases, it scales down to save resources.

### Diagram
```mermaid
graph LR
    A[Client] -->|Submit Job| B[API Service]
    B -->|Insert| C[(Database/Queue)]
    D[KEDA Scaler] -->|Monitor Depth| C
    D -->|Scale Command| E[Kubernetes HPA]
    E -->|Scale Replicas| F[Worker Deployment]
    F -->|Poll & Process| C
```

This ensures the system automatically adapts to load spikes without manual intervention.
