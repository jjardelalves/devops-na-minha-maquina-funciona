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

## Monitoring

Each service exposes Micrometer metrics at `/actuator/prometheus`. A Prometheus
container (`prometheus/`) scrapes all three services every 15s and stores the
time series; see `prometheus/prometheus.yml` for the scrape config.

A Grafana container (`grafana/`) is fully provisioned as code: the Prometheus
datasource and a consolidated dashboard (**Microsserviços — Visão Consolidada**)
are loaded automatically from `grafana/provisioning/` and `grafana/dashboards/`.
The dashboard shows, per service (filterable via the `application` variable):
service status, request rate, 5xx error rate, average and p95 latency, JVM heap,
process CPU, HikariCP connection pool and logback error rate.

| Endpoint | Description |
| --- | --- |
| `http://localhost:3000` | Grafana UI (login `admin` / `admin123`), dashboard under **Dashboards** |
| `http://localhost:9090` | Prometheus UI (query metrics, check scrape target health under **Status → Targets**) |
| `http://localhost:800{1,2,3}/actuator/prometheus` | Raw metrics exposed by each service |

Prometheus and Grafana are not meant to be exposed publicly in production — access them through an SSH tunnel to the VM (`ssh -L 9090:localhost:9090 -L 3000:localhost:3000 <user>@<host>`) rather than opening the ports in the security list.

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

### 1. Authenticate with GitHub Container Registry

All three service images are hosted on ghcr.io. You need to authenticate before pulling them:

```bash
echo YOUR_GITHUB_TOKEN | docker login ghcr.io -u YOUR_GITHUB_USERNAME --password-stdin
```

To generate a token, go to `GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)` and create one with the `read:packages` permission.

### 2. Create the shared Docker network

All three services communicate through an external Docker network:

```bash
docker network create devops-network
```

### 3. Run the full stack

To start all three services together, run from the root of the project:

```bash
docker compose -f docker-compose.prod.yml up -d
```

This will pull the images from their respective registries and start all services in the correct order.

### 4. Verify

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

## Branching Strategy

This project follows a simplified Git-Flow:

* **`main`** — always deployable; represents the latest released state.
* **`develop`** — integration branch; every feature/fix lands here first via PR.
* **`feat/*`, `fix/*`, `chore/*`** — short-lived branches created from `develop` for a single change, merged back via pull request.
* **`release/*`** — cut from `develop` for a tagged release (e.g. `release/v0.3.0-entrega3`, `release/v0.6.0`), merged into `main` and back into `develop`. Not every tag went through a dedicated release branch — some (`v0.1.0`, `v0.2.0`, `v0.4.0`, `v0.5.0`) were tagged directly on `develop`/`main` without one. `hotfix/*` branches were not needed so far, since no post-release production bug required an out-of-band fix.

Releases are tagged `vX.Y.Z-entregaN` (`v0.1.0-entrega1` … `v0.6.0-entrega6`), one per course deliverable.

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/). See `CHANGELOG.md` for a version-by-version summary generated from history.

## Deploy Strategy

Each microservice has its own independent CI/CD pipeline:

* **CI** — triggered on every push and pull request to the service directory. Runs build, lint, and tests with coverage verification (minimum 70%).
* **CD** — triggered on pushes to `develop`. Builds the Docker image and pushes it to `ghcr.io` for all three services. Then deploys to the production VM over SSH from a GitHub-hosted runner.

The deploy uses a recreate strategy — the existing container is stopped and replaced with the new image. The shared `devops-network` is preserved between deploys to keep inter-service communication intact.

## Environment Variables

Each service reads the following environment variables (with defaults for local development):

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
| `PATCH` | `/products/{id}` | Update a product |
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
├── docker-compose.prod.yml    # Root compose — starts all services (products, cart, orders, prometheus, grafana) together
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
├── orders/                    # Order management microservice
│   ├── src/main/java/         # Controllers, Services, Repositories, Models, DTOs
│   ├── src/main/resources/    # application.properties
│   ├── Dockerfile             # Multi-stage build (Gradle Alpine → JRE Alpine)
│   ├── docker-compose.yml     # orders-api + orders-db (PostgreSQL)
│   └── build.gradle
├── prometheus/                # Metrics collection
│   ├── prometheus.yml         # Scrape config for the 3 services' /actuator/prometheus
│   └── docker-compose.yml     # prom/prometheus container
└── grafana/                   # Metrics visualization
    ├── provisioning/          # Datasource (Prometheus) + dashboard provider config
    ├── dashboards/            # Consolidated microservices dashboard (JSON)
    └── docker-compose.yml     # grafana/grafana container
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
        │  │ Compute VM (VM.Standard.E2.1.  │ │
        │  │ Micro, Ubuntu 22.04, public IP)│ │
        │  │  docker network: devops-network│ │
        │  │  products :8001  cart :8002    │ │
        │  │  orders   :8003  + 3x Postgres │ │
        │  └────────────────────────────────┘ │
        └─────────────────────────────────────┘
```

| Resource | Description |
|----------|-------------|
| VCN | `10.0.0.0/16`, DNS label `devopsvcn` |
| Internet Gateway + Route Table | default route `0.0.0.0/0` to the internet |
| Public Subnet | `10.0.1.0/24` |
| Security List | ingress TCP 22, 8001, 8002, 8003; egress unrestricted |
| Compute Instance | `VM.Standard.E2.1.Micro`, Ubuntu 22.04, IP público, chave SSH |

### 1. Provisioning (Terraform)

**Prerequisites:** an OCI account, an OCI API key pair, and an SSH key pair.

The Terraform workflow (`.github/workflows/terraform.yml`) runs
`init → validate → plan → apply` on pushes to `terraform/**` (or via
**Run workflow**). Configure these repository secrets once:

| Secret | Description |
|--------|-------------|
| `TF_VAR_TENANCY_OCID` | Tenancy OCID |
| `TF_VAR_USER_OCID` | User OCID |
| `TF_VAR_FINGERPRINT` | API key fingerprint |
| `OCI_API_KEY` | Contents of the API private key |
| `TF_VAR_COMPARTMENT_ID` | Compartment OCID |
| `TF_VAR_REGION` | Region (e.g. `sa-saopaulo-1`) |
| `TF_VAR_SSH_PUBLIC_KEY` | SSH public key for the VM |

To run locally: copy `terraform/terraform.tfvars.example` to
`terraform/terraform.tfvars`, fill in the values, and run:

```bash
cd terraform
terraform init
terraform plan
terraform apply
terraform output instance_ip   # public IP of the VM
```

**After apply:** copy the `instance_ip` output into the `SSH_HOST` secret (see Deploy).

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
cp inventory.ini.example inventory.ini   # edit with the VM IP
ansible-playbook -i inventory.ini playbook.yml
```

### 3. Deployment (GitHub Actions → GHCR → VM)

Each service has a workflow (`products-ci.yml`, `cart-ci.yml`,
`orders-ci.yml`):

1. **build-and-test** — compiles, lints (Checkstyle), and runs tests (coverage ≥ 70%).
2. **docker-build** — builds and publishes to `ghcr.io/<owner>/<repo>/<service>`
   with tags `latest`, branch name, and `sha-<hash>`. Runs on any push
   (except pull requests) and on manual dispatch.
3. **deploy** — reuses `deploy-service.yml`: SSH into the VM → `docker login ghcr.io`
   → `docker compose -f /opt/app/<service>/docker-compose.yml pull <service>-api`
   → `up -d --no-build` → `image prune` → health check at `/health`.
   Triggered on **push to `develop`** and on **manual dispatch** (`workflow_dispatch`)
   from any branch. The Compose files on the VM always pull the `:latest` tag.

Prometheus has its own workflow (`prometheus-cd.yml`), triggered on changes to
`prometheus/**`: it re-runs Ansible (to sync `prometheus.yml` to the VM), then
pulls and restarts the `prom/prometheus` container, and checks
`http://localhost:9090/-/healthy`. There is no build step — it uses the
official upstream image.

**Required secrets for deploy:**

| Secret | Description |
|--------|-------------|
| `SSH_HOST` | Public IP of the VM (from the Terraform output) |
| `SSH_USER` | SSH user (`ubuntu`) |
| `SSH_PORT` | SSH port (`22`) |
| `SSH_PRIVATE_KEY` | SSH private key (pair of `TF_VAR_SSH_PUBLIC_KEY`) |
| `GHCR_TOKEN` | Token with `read:packages` (used by the VM to pull from GHCR) |

### First-time bootstrap / manual validation

Since `SSH_HOST` is set manually, the first deploy is orchestrated by a
dedicated workflow — also useful to **validate everything manually before
merging to `develop`**:

1. Run the **Terraform** workflow and copy the `instance_ip` from its output.
2. Set the secrets `SSH_HOST` (= IP), `SSH_USER`, `SSH_PORT`,
   `SSH_PRIVATE_KEY`, and `GHCR_TOKEN`.
3. Run the service workflows (`workflow_dispatch`) from your branch
   to build and publish the `:latest` images to GHCR.
4. Run the **Deploy All (bootstrap)** workflow (`workflow_dispatch`): it
   runs Ansible (configures the VM), brings up the 3 services in sequence
   pulling the `:latest` tag, then starts Prometheus.

After that, every push to `develop` touching a service directory triggers
build + deploy automatically. Manual dispatch (`workflow_dispatch`) works
from any branch for validation. Reconfiguration is only needed if the VM
is recreated (new IP → update `SSH_HOST`).

## Kubernetes Deployment

In addition to the Docker Compose deployment above, the full stack is also available as Kubernetes manifests (`k8s/`), validated end-to-end on a local **kind** cluster and deployable to the production VM via **k3s** (a lightweight, single-node Kubernetes distribution) running alongside the existing Docker Compose stack.

### Manifest Structure

```text
k8s/
├── namespace.yaml                  # devops-project namespace
├── service-urls-configmap.yaml     # Shared ConfigMap: PRODUCT/CART/ORDERS_SERVICE_URL
├── create-db-secrets.sh            # Creates the 3 DB credential Secrets (local/kind use)
├── products/
│   ├── deployment.yaml             # products-api Deployment (Service, imagePullSecret, resources)
│   ├── service.yaml                # products-api ClusterIP Service
│   ├── db-statefulset.yaml         # products-db StatefulSet + PVC
│   └── db-service.yaml             # products-db headless Service
├── cart/                           # Same structure as products/
├── orders/                         # Same structure as products/
├── prometheus/                     # ConfigMap, Deployment, PVC, Service
└── grafana/                        # 2 ConfigMaps (provisioning + dashboards), Deployment, PVC, Service
```

Files are named by resource kind only (`deployment.yaml`, `service.yaml`, ...) since the folder already gives the service context.

### Design Decisions

| Resource | Used for | Why |
| --- | --- | --- |
| `Deployment` | The 3 APIs, Prometheus, Grafana | Stateless workloads — any replica can serve any request. |
| `StatefulSet` | The 3 PostgreSQL databases | Each replica gets its own `PersistentVolumeClaim`; kept at `replicas: 1` since scaling a plain Postgres image would create divergent databases, not a real synchronized cluster. |
| Headless `Service` (`clusterIP: None`) | Each database | Required as the `serviceName` governing Service for a StatefulSet; gives stable per-Pod DNS. |
| `ConfigMap` (`service-urls`) | Inter-service URLs | Shared by `cart` and `orders`, avoiding duplicating the same value across Deployments. |
| `Secret` (`<service>-db-credentials`) | DB username/password | Never committed to the repo — created imperatively (see below). |
| `imagePullSecrets` (`ghcr-secret`) | The 3 API Deployments | GHCR images are private. |
| `resources.requests`/`limits` | Every container | Set on every Deployment/StatefulSet to bound CPU/memory usage. |

### Secrets

Database credentials are **never stored as YAML in the repository** — only `ConfigMap`s (non-sensitive config) are versioned. Secrets are created directly in the cluster:

* **Locally (kind):** run `k8s/create-db-secrets.sh` once before applying the manifests. It creates the 3 `Secret`s with a random password (or reads `PRODUCTS_DB_PASSWORD`/`CART_DB_PASSWORD`/`ORDERS_DB_PASSWORD` from the environment if set).
* **On the VM (k3s):** the `k3s_setup` Ansible role creates them automatically on first deploy only (skipped on subsequent runs, since Postgres doesn't pick up a changed password after its data directory is already initialized).

### Running Locally (kind)

```bash
kind create cluster
bash k8s/create-db-secrets.sh
kubectl apply -f k8s/ -R

# Access a service (repeat per service/port)
kubectl port-forward -n devops-project svc/products-api 8001:8001
```

### Automated Deployment (k3s on the VM)

| Component | Description |
| --- | --- |
| `ansible/roles/k3s_setup` | Installs k3s, waits for the API to be ready, creates the namespace, the `ghcr-secret`, and the DB credential Secrets (first run only). |
| `.github/workflows/k8s-cd.yml` | Triggered on changes to `k8s/**`. Runs the Ansible role, copies `k8s/` to the VM via SCP, applies it with `kubectl apply -f k8s/ -R` over SSH, then waits on `kubectl rollout status` for every Deployment/StatefulSet. |

No new secrets are required — it reuses `SSH_HOST`, `SSH_USER`, `SSH_PORT`, `SSH_PRIVATE_KEY`, and `GHCR_TOKEN` from the existing deploy setup.

### Validation

All manifests were applied successfully to a local kind cluster (every Pod `Running`), Prometheus was confirmed scraping all 3 services (`up` in `/api/v1/targets`), Grafana's datasource and dashboard were confirmed provisioned correctly, and a full end-to-end smoke test passed: create a product → add it to a cart → create an order (exercising the real `orders → cart` and `orders → products` calls over the cluster network) → verify stock was debited and the cart cleared → clean up all test data.

### Known Limitations

* Not yet deployed to the production VM — pending an unrelated, pre-existing infrastructure issue (`SSH_HOST` pointing to a stale IP).
* No `readinessProbe`/`livenessProbe` configured yet — a Service can route traffic to a Pod before it has finished connecting to its database.
* No Ingress — external access today is via `kubectl port-forward` only.
* All Deployments run with `replicas: 1` — sufficient for the current scope; the stateless services already support scaling without structural changes.

## Stopping the Services

```bash
# Stop all services from the root
docker compose -f docker-compose.prod.yml down

# Or stop each service individually
cd products && docker compose down
cd ../cart && docker compose down
cd ../orders && docker compose down

# Optionally remove the shared network
docker network rm devops-network
```

To also remove persisted database volumes:

```bash
docker compose -f docker-compose.prod.yml down -v
```
