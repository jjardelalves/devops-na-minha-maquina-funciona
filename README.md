# Na Minha Máquina Funciona — E-Commerce Microservices

A microservices-based e-commerce backend built with **Spring Boot 4**, featuring independent services for product catalog management, shopping cart operations, and order processing. Each service has its own PostgreSQL database and communicates via REST over a shared Docker network.

## Architecture Overview

```
┌────────────┐       ┌────────────┐       ┌────────────┐
│  Products  │◄──────│    Cart    │◄──────│   Orders   │
│   :8001    │       │   :8002    │       │   :8003    │
└─────┬──────┘       └─────┬──────┘       └─────┬──────┘
      │                    │                    │
 ┌────┴────┐          ┌────┴────┐          ┌────┴────┐
 │ PG :5432│          │ PG :5433│          │ PG :5434│
 │products │          │ cart_db │          │orders_db│
 └─────────┘          └─────────┘          └─────────┘
```

| Service | Port | Database | Description |
|---------|------|----------|-------------|
| **products** | 8001 | `products_db` (5432) | CRUD for the product catalog (name, description, price, stock). |
| **cart** | 8002 | `cart_db` (5433) | Shopping cart per user. Fetches product info from the Products service. |
| **orders** | 8003 | `orders_db` (5434) | Creates orders from a user's cart, validates stock, debits inventory, and manages order lifecycle (`CREATED → PAID → SHIPPED → DELIVERED`). |

Inter-service communication uses **RestTemplate** over the `devops-network` Docker bridge network.

## Technologies Used

| Category | Technology |
|----------|------------|
| Language | Java 17 |
| Framework | Spring Boot 4.0.6, Spring Data JPA, Spring Web MVC |
| Build | Gradle 9.x (Gradle Wrapper) |
| Database | PostgreSQL 16 (Alpine), H2 (tests) |
| Containerization | Docker (multi-stage builds), Docker Compose |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Utilities | Lombok, Spring Boot Actuator, Spring Boot DevTools |
| Testing | JUnit 5, Mockito, MockMvc |

## Prerequisites

- **Docker** ≥ 20.x and **Docker Compose** ≥ 2.x
- **Java 17** (only required for local development without Docker)

## Setup and Run Instructions

### 1. Create the shared Docker network

All three services communicate through an external Docker network:

```bash
docker network create devops-network
```

### 2. Start the services

Start each service from its own directory. The recommended order is **products → cart → orders**, as downstream services depend on upstream ones.

```bash
# Products service
cd products
docker compose up -d --build

# Cart service
cd ../cart
docker compose up -d --build

# Orders service
cd ../orders
docker compose up -d --build
```

### 3. Verify

```bash
# Health check (each service exposes /health)
curl http://localhost:8001/health   # {"status":"UP"}
curl http://localhost:8002/health   # {"status":"UP"}
curl http://localhost:8003/health   # {"status":"UP"}
```

### Running locally without Docker

Each service can be run directly with Gradle (requires a local PostgreSQL instance or environment variable overrides):

```bash
cd products
./gradlew bootRun
```

Or using the Makefile targets:

```bash
make executar-aplicacao   # products / cart
make run-aplication       # orders
```

## Environment Variables

Each service reads the following environment variables (with defaults for local development):

### Products Service (`:8001`)

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `products_db` | Database name |
| `DB_USER` | `products` | Database user |
| `DB_PASS` | `products123` | Database password |

### Cart Service (`:8002`)

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `cart_db` | Database name |
| `DB_USER` | `cart` | Database user |
| `DB_PASS` | `cart123` | Database password |
| `PRODUCT_SERVICE_URL` | `http://products-api:8001/products` | Products service base URL |

### Orders Service (`:8003`)

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `orders_db` | Database name |
| `DB_USER` | `orders` | Database user |
| `DB_PASS` | `orders123` | Database password |
| `PRODUCT_SERVICE_URL` | `http://localhost:8001/products` | Products service base URL |
| `CART_SERVICE_URL` | `http://localhost:8002/cart` | Cart service base URL |

## API Endpoints

### Products Service — `http://localhost:8001`

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/products` | List all products |
| `GET` | `/products/{id}` | Get a product by ID |
| `GET` | `/products/search?name={name}` | Search products by name |
| `POST` | `/products` | Create a new product |
| `PUT` | `/products/{id}` | Update a product |
| `DELETE` | `/products/{id}` | Delete a product |
| `GET` | `/health` | Health check |

**Create a product:**

```bash
curl -X POST http://localhost:8001/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mechanical Keyboard",
    "description": "RGB backlit, hot-swappable switches",
    "price": 249.90,
    "stock": 50
  }'
```

**Search products:**

```bash
curl "http://localhost:8001/products/search?name=keyboard"
```

---

### Cart Service — `http://localhost:8002`

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/cart/{userId}` | List items in user's cart |
| `POST` | `/cart/{userId}/{productId}` | Add item to cart (optional `quantity` in body, defaults to 1) |
| `PATCH` | `/cart/{userId}/{productId}` | Update item quantity |
| `DELETE` | `/cart/{userId}/{productId}` | Remove item from cart |
| `DELETE` | `/cart/{userId}` | Clear entire cart |
| `GET` | `/health` | Health check |

**Add item to cart:**

```bash
curl -X POST http://localhost:8002/cart/1/1 \
  -H "Content-Type: application/json" \
  -d '{"quantity": 2}'
```

**Update quantity:**

```bash
curl -X PATCH http://localhost:8002/cart/1/1 \
  -H "Content-Type: application/json" \
  -d '{"quantity": 5}'
```

---

### Orders Service — `http://localhost:8003`

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/orders?userId={userId}` | Create an order from user's cart |
| `GET` | `/orders` | List all orders |
| `GET` | `/orders/{id}` | Get order by ID |
| `GET` | `/orders/users/{userId}` | Get all orders for a user |
| `GET` | `/orders/users/{userId}/{id}` | Get a specific user order |
| `PATCH` | `/orders/{id}/status` | Advance order status |
| `GET` | `/health` | Health check |

**Create an order** (requires items in the user's cart):

```bash
curl -X POST "http://localhost:8003/orders?userId=1"
```

**Advance order status** (`CREATED → PAID → SHIPPED → DELIVERED`):

```bash
curl -X PATCH http://localhost:8003/orders/1/status
```

---

### Swagger UI

Each service exposes interactive API documentation:

| Service | Swagger UI URL |
|---------|---------------|
| Products | http://localhost:8001/swagger-ui/index.html |
| Cart | http://localhost:8002/swagger-ui/index.html |
| Orders | http://localhost:8003/swagger-ui/index.html |

## How to Run Tests

The **cart** service includes unit and integration tests. Other services include a basic application context test.

```bash
# Run all tests for a service
cd cart
./gradlew test

# Run a specific test class
./gradlew test --tests CarrinhoServiceTest
```

Using Makefile:

```bash
# All tests
make executar-todos-testes          # products / cart
make run-all-tests                  # orders

# Specific test class
make executar-teste-unitario NOME_CLASSE=CarrinhoServiceTest
make run-unit-test NOME_CLASSE=Devops261ApplicationTests
```

The cart service uses an **H2 in-memory database** for tests (configured in `application-test.properties`), with bean definition overriding enabled to mock `RestTemplate`.

## Project Structure

```
.
├── products/                  # Product catalog microservice
│   ├── src/main/java/         # Controllers, Services, Repositories, Models, DTOs
│   ├── src/main/resources/    # application.properties
│   ├── Dockerfile             # Multi-stage build (JDK 17 → JRE 17)
│   ├── docker-compose.yml     # products-api + products-db (PostgreSQL)
│   └── build.gradle
├── cart/                      # Shopping cart microservice
│   ├── src/main/java/         # Controllers, Services, Repositories, Models, DTOs
│   ├── src/test/              # Unit + integration tests
│   ├── Dockerfile             # Multi-stage build (Gradle Alpine → JRE Alpine)
│   ├── docker-compose.yml     # cart-api + cart-db (PostgreSQL)
│   └── build.gradle
└── orders/                    # Order management microservice
    ├── src/main/java/         # Controllers, Services, Repositories, Models, DTOs
    ├── Dockerfile             # Multi-stage build (Gradle Alpine → JRE Alpine)
    ├── docker-compose.yaml    # orders-api + orders-db (PostgreSQL)
    └── build.gradle
```

## CI/CD Pipeline

Each service has a GitHub Actions workflow triggered on pushes and pull requests to `main` and `develop`, scoped to its own directory (e.g. `paths: 'cart/**'`). Every workflow follows the same three-job structure:

1. **build-and-test** — compiles, lints (Checkstyle), runs tests, and verifies coverage (≥ 70% via JaCoCo).
2. **docker-build** — builds the Docker image and pushes to **GitHub Container Registry (GHCR)**. Runs on every push after tests pass. Images are tagged by branch name and by commit SHA (`sha-<hash>`) for traceability.
3. **deploy** — SSHs into the production VM, pulls the new image, and restarts the service. Runs only on push to `main`, after `docker-build` succeeds.

### Deploy Strategy

Each service is deployed independently on a single VM using a **rolling update via Docker Compose**:

1. `docker compose pull <service>-api` — downloads the new image while the old container is still running.
2. `docker compose up -d --no-build` — Docker Compose recreates only the changed container, keeping the database untouched.
3. `docker image prune -f` — cleans up old image layers.

Rollback is done by re-tagging or redeploying a previous `sha-<hash>` image.

### Required GitHub Secrets

Configure once under **Settings → Secrets and variables → Actions** — shared by all service workflows:

| Secret | Description |
|--------|-------------|
| `SSH_HOST` | VM IP or hostname |
| `SSH_USER` | SSH user (e.g. `ubuntu`) |
| `SSH_PRIVATE_KEY` | SSH private key (PEM format) |
| `GHCR_TOKEN` | Personal Access Token with `read:packages` scope (used by the VM to pull from GHCR) |

The VM must have Docker installed and each service's `docker-compose.yml` at `/opt/app/<service>/`.

## Stopping the Services

```bash
cd products && docker compose down
cd ../cart && docker compose down
cd ../orders && docker compose down

# Optionally remove the shared network
docker network rm devops-network
```

To also remove persisted database volumes:

```bash
docker compose down -v
```
