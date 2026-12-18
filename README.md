# PayLink

**A modular digital payment platform for customers, agents, and billers.**

PayLink is a digital payment application that enables customers to manage their wallets and pay bills through registered billers. The platform supports account management, payment processing, fees and commissions, refunds, and notifications.

## Features

- **Accounts and Wallets:** Customer and agent account and wallet management.
- **Biller Catalog:** Management of available billers and their services.
- **Payment Processing:** Processing bill payments and tracking payment statuses.
- **Biller Integration:** Integration with external billers through dedicated adapters.
- **Fees and Commissions:** Calculation and management of transaction fees and agent commissions.
- **Refunds:** Handling failed payments and refund processing.
- **Notifications:** Asynchronous communication using RabbitMQ.
- **Audit Logging:** Recording important system activities and financial operations.

## Architecture

PayLink follows a **Modular Monolithic Architecture**. Its business responsibilities are organized into separate modules within one Spring Boot application.

The application uses PostgreSQL for persistent data storage, Flyway for database schema migrations, and RabbitMQ for asynchronous communication.

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 17, Spring Boot |
| Architecture | Modular Monolith |
| Database | PostgreSQL 16 |
| Database Migrations | Flyway |
| Message Broker | RabbitMQ 4 |
| Build Tool | Maven |
| Containerization | Docker |
| Orchestration | Docker Compose |
| CI | GitHub Actions |
| API Documentation | OpenAPI / Swagger |

## Getting Started

### Prerequisites

Install the following:

- Git
- Docker Desktop or Docker Engine with the Docker Compose plugin

Make sure Docker is running before starting PayLink.

### Run PayLink in two commands

**Command 1 – Clone the repository:**

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
```

**Command 2 – Configure and start the application:**

Run this command from the directory containing the cloned repository:

```bash
cd PayLink && cp .env.example .env && docker compose up --build -d
```

Docker Compose will:

1. Start the PostgreSQL database.
2. Wait for PostgreSQL to become healthy.
3. Build the PayLink application image using the Dockerfile.
4. Start the Spring Boot application.
5. Start RabbitMQ.

Flyway applies the database migrations when the application starts.

The application is available at:

**http://localhost:8080**

### Environment Configuration

The repository includes an `.env.example` file containing development-only configuration.

Example:

```dotenv
DB_NAME=paylink
DB_USER=paylink
DB_PASSWORD=paylink_dev_password
DB_PORT=5432

INITIAL_ADMIN_NAME=PayLink Admin
INITIAL_ADMIN_EMAIL=admin@paylink.local
INITIAL_ADMIN_PASSWORD=ChangeThisDevPassword123!
```

These values are intended for local development only. Do not use them in production.

The `.env` file is used by Docker Compose to configure the database and initial administrator account. It should not be committed to Git.

## Docker Services

The current Docker Compose configuration defines the following services:

| Service | Description | Port |
|---|---|---|
| `app` | PayLink Spring Boot application | 8080 |
| `db` | PostgreSQL database | Configured by `DB_PORT` |
| `rabbitmq` | RabbitMQ message broker | 5672 |
| `rabbitmq` management | RabbitMQ web management interface | 15672 |

The database uses a named Docker volume (`pgdata`) to persist data between container restarts.

### Useful Docker Commands

Check running containers:

```bash
docker compose ps
```

View application logs:

```bash
docker compose logs -f app
```

View logs for all services:

```bash
docker compose logs -f
```

Restart the application:

```bash
docker compose restart app
```

## API Documentation

PayLink provides REST APIs documented using OpenAPI.

If Swagger UI is enabled in the application configuration, it can typically be accessed at:

```text
http://localhost:8080/swagger-ui/index.html
```

## Database and Migrations

PayLink uses PostgreSQL 16 as its relational database.

Flyway manages database schema migrations. Migration scripts are stored in:

```text
src/main/resources/db/migration/
```

Migrations are applied automatically during application startup.

## Testing

The project uses Maven for building and running automated tests.

Run the complete test suite locally:

**Linux / macOS:**

```bash
./mvnw clean verify
```

**Windows:**

```powershell
.\mvnw.cmd clean verify
```

Integration tests that use Testcontainers require Docker to be running.

## CI Pipeline

PayLink uses GitHub Actions to automate code quality checks and testing.

The current pipeline:

1. Checks out the repository.
2. Sets up Java 17.
3. Checks code formatting using Spotless.
4. Builds the application.
5. Executes automated tests using Maven.

The workflow runs on pushes and pull requests targeting the `main` branch.

## Stopping PayLink

Stop the containers:

```bash
docker compose down
```

To remove the containers and the persisted database volume:

```bash
docker compose down -v
```

**Warning:** The second command permanently removes the local PostgreSQL data stored in the Docker volume.

## Project Status

PayLink is an academic software engineering project developed as part of a university year-work assignment.

The project demonstrates modular software architecture, database design, REST API development, asynchronous communication, automated testing, containerization, and continuous integration.