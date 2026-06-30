# Na Minha Máquina Funciona — E-Commerce Microservices

A microservices-based e-commerce backend built with **Spring Boot 4**, featuring independent services for product catalog management, shopping cart operations, and order processing. Each service has its own PostgreSQL database and communicates via REST over a shared Docker network.

## Architecture Overview

```text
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
| --- | --- | --- | --- |
| **products** | 8001 | `products_db` (5432) | CRUD for the product catalog (name, description, price, stock). |
| **cart** | 8002 | `cart_db` (5433) | Shopping cart per user. Fetches product info from the Products service. |
| **orders** | 8003 | `orders_db` (5434) | Creates orders from a user's cart, validates stock, debits inventory, and manages order lifecycle (`CREATED → PAID → SHIPPED → DELIVERED`). |

Inter-service communication uses **RestTemplate** over the `devops-network` Docker bridge network.

## Technologies Used

| Category | Technology |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 4.0.6, Spring Data JPA, Spring Web MVC |
| Build | Gradle 9.x (Gradle Wrapper) |
| Database | PostgreSQL 16 (Alpine), H2 (tests) |
| Containerization | Docker (multi-stage builds), Docker Compose |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Utilities | Lombok, Spring Boot Actuator, Spring Boot DevTools |
| Testing | JUnit 5, Mockito, MockMvc |

## Prerequisites

* **Docker** ≥ 20.x and **Docker Compose** ≥ 2.x
* **Java 17** (only required for local development without Docker)

## Setup and Run Instructions

### 1. Configure environment variables

Copy the `.env.example` file to `.env` at the root of the project:

```bash
cp .env.example .env
```

Fill in the required variables:

| Variable | Description | Value |
| --- | --- | --- |
| `DOCKERHUB_USERNAME` | Docker Hub username for the products image | `ruivinha` |

### 2. Authenticate with GitHub Container Registry

The cart and orders images are hosted on ghcr.io. You need to authenticate before pulling them:

```bash
echo YOUR_GITHUB_TOKEN | docker login ghcr.io -u YOUR_GITHUB_USERNAME --password-stdin
```

To generate a token, go to `GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)` and create one with the `read:packages` permission.

### 3. Create the shared Docker network

All three services communicate through an external Docker network:

```bash
docker network create devops-network
```

### 4. Run the full stack

To start all three services together, run from the root of the project:

```bash
docker compose up -d
```

This will pull the images from their respective registries and start all services in the correct order.

### 5. Verify

```bash
curl http://localhost:8001/health   # {"status":"UP"}
curl http://localhost:8002/health   # {"status":"UP"}
curl http://localhost:8003/health   # {"status":"UP"}
```

### Running services individually

To start each service from its own directory:

```bash
# Products service
cd products
docker compose up -d

# Cart service
cd ../cart
docker compose up -d

# Orders service
cd ../orders
docker compose up -d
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

## Deploy Strategy

Each microservice has its own independent CI/CD pipeline:

* **CI** — triggered on every push and pull request to the service directory. Runs build, lint, and tests with coverage verification (minimum 70%).
* **CD** — triggered on pushes to `main` and `develop`. Builds the Docker image and pushes it to the registry (Docker Hub for products, ghcr.io for cart and orders). Then deploys to the production VM via a self-hosted GitHub Actions runner.

The deploy uses a recreate strategy — the existing container is stopped and replaced with the new image. The shared `devops-network` is preserved between deploys to keep inter-service communication intact.

## Environment Variables

Each service reads the following environment variables (with defaults for local development):

### Root (`.env`)

| Variable | Description | Value |
| --- | --- | --- |
| `DOCKERHUB_USERNAME` | Docker Hub username for the products image | `ruivinha` |

### Products Service (`:8001`)

| Variable | Default | Description |
| --- | --- | --- |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `products_db` | Database name |
| `DB_USER` | `products` | Database user |
| `DB_PASS` | `products123` | Database password |

### Cart Service (`:8002`)

| Variable | Default | Description |
| --- | --- | --- |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `cart_db` | Database name |
| `DB_USER` | `cart` | Database user |
| `DB_PASS` | `cart123` | Database password |
| `PRODUCT_SERVICE_URL` | `http://products-api:8001/products` | Products service base URL |

### Orders Service (`:8003`)

| Variable | Default | Description |
| --- | --- | --- |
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
| --- | --- | --- |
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
| --- | --- | --- |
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
| --- | --- | --- |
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

| Service | Swagger UI URL |
| --- | --- |
| Products | http://localhost:8001/swagger-ui/index.html |
| Cart | http://localhost:8002/swagger-ui/index.html |
| Orders | http://localhost:8003/swagger-ui/index.html |

## How to Run Tests

```bash
cd cart
./gradlew test

./gradlew test --tests CarrinhoServiceTest
```

Using Makefile:

```bash
make executar-todos-testes          # products / cart
make run-all-tests                  # orders

make executar-teste-unitario NOME_CLASSE=CarrinhoServiceTest
make run-unit-test NOME_CLASSE=Devops261ApplicationTests
```

The cart service uses an **H2 in-memory database** for tests (configured in `application-test.properties`), with bean definition overriding enabled to mock `RestTemplate`.

## Project Structure

```text
.
├── docker-compose.yml         # Root compose — starts all three services together
├── .env.example               # Environment variables template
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
    ├── docker-compose.yml     # orders-api + orders-db (PostgreSQL)
    └── build.gradle
```

## Infrastructure & Deployment

The environment is fully reproducible: **Terraform** provisions the cloud
infrastructure, **Ansible** configures the VM, and **GitHub Actions** builds,
publishes (GHCR) and deploys each service.

### Infrastructure Architecture (OCI)

Provisioned by Terraform (`terraform/`) on Oracle Cloud Infrastructure:

```
                       Internet
                          │
                  ┌───────┴────────┐
                  │ Internet GW    │
                  └───────┬────────┘
        VCN 10.0.0.0/16   │  (route table: 0.0.0.0/0 → IGW)
        ┌─────────────────┴───────────────────┐
        │  Public Subnet 10.0.1.0/24          │
        │  Security List (ingress):           │
        │    22 (SSH), 8001, 8002, 8003       │
        │  ┌────────────────────────────────┐ │
        │  │ Compute VM (VM.Standard.E2.1.   │ │
        │  │ Micro, Ubuntu 22.04, public IP) │ │
        │  │  docker network: devops-network │ │
        │  │  products :8001  cart :8002     │ │
        │  │  orders   :8003  + 3x PostgreSQL │ │
        │  └────────────────────────────────┘ │
        └──────────────────────────────────────┘
```

| Resource | Description |
|----------|-------------|
| VCN | `10.0.0.0/16`, DNS label `devopsvcn` |
| Internet Gateway + Route Table | rota default `0.0.0.0/0` para a internet |
| Public Subnet | `10.0.1.0/24` |
| Security List | ingress TCP 22, 8001, 8002, 8003; egress liberado |
| Compute Instance | `VM.Standard.E2.1.Micro`, Ubuntu 22.04, IP público, chave SSH |

### 1. Provisioning (Terraform)

**Prerequisites:** conta OCI, par de chaves de API OCI, par de chaves SSH.

The Terraform workflow (`.github/workflows/terraform.yml`) runs
`init → validate → plan → apply` on pushes to `terraform/**` (or via
**Run workflow**). Configure these repository secrets once:

| Secret | Description |
|--------|-------------|
| `TF_VAR_TENANCY_OCID` | OCID do tenancy |
| `TF_VAR_USER_OCID` | OCID do usuário |
| `TF_VAR_FINGERPRINT` | fingerprint da chave de API |
| `OCI_API_KEY` | conteúdo da chave privada da API |
| `TF_VAR_COMPARTMENT_ID` | OCID do compartment |
| `TF_VAR_REGION` | região (ex.: `sa-saopaulo-1`) |
| `TF_VAR_SSH_PUBLIC_KEY` | chave pública SSH para a VM |

Para rodar localmente: copie `terraform/terraform.tfvars.example` para
`terraform/terraform.tfvars`, preencha os valores e execute:

```bash
cd terraform
terraform init
terraform plan
terraform apply
terraform output instance_ip   # IP público da VM
```

**After apply:** copie o `instance_ip` para o secret `SSH_HOST` (veja Deploy).

### 2. VM Configuration (Ansible)

`ansible/playbook.yml` (role `vm_setup`) prepares the VM **idempotently**:
installs Docker Engine + Compose plugin + git, enables Docker, creates the
external `devops-network`, and places each `docker-compose.yml` under
`/opt/app/<service>/`. It does **not** start the services — that is the
deploy step's job.

Run via GitHub Actions (`Configure VM (Ansible)` workflow → **Run workflow**,
or automatically on changes to `ansible/**`). Required secrets: `SSH_HOST`,
`SSH_USER`, `SSH_PORT`, `SSH_PRIVATE_KEY`.

Run locally:

```bash
cd ansible
cp inventory.ini.example inventory.ini   # edite com o IP da VM
ansible-playbook -i inventory.ini playbook.yml
```

### 3. Deployment (GitHub Actions → GHCR → VM)

Each service has a workflow (`products-cd.yml`, `cart-ci.yml`,
`orders-ci.yml`):

1. **build-and-test** — compila, lint (Checkstyle) e testes (cobertura ≥ 70%).
2. **docker-build** — builda e publica em `ghcr.io/<owner>/<repo>/<service>`
   com as tags `latest`, nome da branch e `sha-<hash>`. Roda em qualquer push
   (exceto pull request) e em execução manual.
3. **deploy** — reutiliza `deploy-service.yml`: SSH na VM → `docker login ghcr.io`
   → `docker compose -f /opt/app/<service>/docker-compose.yml pull <service>-api`
   → `up -d --no-build` → `image prune` → health check em `/health`.
   Dispara em **push para `develop`** e em **execução manual** (`workflow_dispatch`)
   a partir de qualquer branch. Os composes na VM consomem a tag `:latest`.

**Required secrets for deploy:**

| Secret | Description |
|--------|-------------|
| `SSH_HOST` | IP público da VM (do output do Terraform) |
| `SSH_USER` | usuário SSH (`ubuntu`) |
| `SSH_PORT` | porta SSH (`22`) |
| `SSH_PRIVATE_KEY` | chave privada SSH (par da `TF_VAR_SSH_PUBLIC_KEY`) |
| `GHCR_TOKEN` | token com `read:packages` (a VM usa para puxar do GHCR) |

### First-time bootstrap / validação manual

Como o `SSH_HOST` é setado manualmente, o primeiro deploy é encadeado por um
workflow dedicado — útil também para **validar tudo manualmente antes de
mergear para `develop`**:

1. Rode o workflow **Terraform** e copie o `instance_ip` do output.
2. Defina os secrets `SSH_HOST` (= IP), `SSH_USER`, `SSH_PORT`,
   `SSH_PRIVATE_KEY` e `GHCR_TOKEN`.
3. Rode os workflows de serviço (`workflow_dispatch`) a partir da sua branch
   para buildar e publicar as imagens `:latest` no GHCR.
4. Rode o workflow **Deploy All (bootstrap)** (`workflow_dispatch`): ele
   executa o Ansible (configura a VM) e sobe os 3 serviços em sequência,
   puxando a tag `:latest`.

Depois disso, cada push em `develop` aos diretórios de serviço dispara
build + deploy automaticamente. A execução manual (`workflow_dispatch`)
funciona a partir de qualquer branch para validação. Só é preciso reconfigurar
se a VM for recriada (novo IP → atualizar `SSH_HOST`).

## Stopping the Services

```bash
# Stop all services from the root
docker compose down

# Or stop each service individually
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
