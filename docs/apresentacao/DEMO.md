# Demo "Na Minha Máquina Funciona"


Pré-requisitos já resolvidos antes de gravar:
- Imagens `products`, `cart`, `orders` construídas localmente (`docker images | grep devops-project`).
- Rede `devops-network` criada.
- Stack de pé via `docker compose -f docker-compose.prod.yml up -d` (products, cart, orders, prometheus, grafana).
- Testes de integração dos 3 serviços passando (rodados via Docker).
- Terminal com fonte grande, abas já abertas: terminal, navegador (Swagger, Grafana, GitHub Actions), editor com o repo aberto.

Comandos de apoio, prontos para colar durante a gravação, estão em
`docs/apresentacao/demo.sh` (fluxo produto → carrinho → pedido → métricas,
idempotente, pode rodar mais de uma vez).

---


## 1. Testes

Os três serviços têm testes de integração reais (Spring context + H2, sem mocks de banco).

```bash
docker run --rm -v "$(pwd)/orders":/home/gradle/src -w /home/gradle/src \
  eclipse-temurin:17-jdk ./gradlew test --tests "com.ccufcg.devops261.integration.OrderIntegrationTest" --no-daemon
```

> "Esse teste aqui, `getUserOrder`, pegou recentemente um bug real de troca de
> argumentos entre o controller e o service — o controller chamava
> `findUserOrder(id, userId)` mas o service esperava `(userId, orderId)`.
> Como Java resolve por posição e não por nome, os valores entravam trocados e
> a busca praticamente nunca encontrava o pedido certo. O teste pegou, e a
> correção foi trocar a ordem dos argumentos na chamada."

(Opcional: mostre o diff do fix no editor/git.)

## 2. Subindo o sistema

```bash
docker compose -f docker-compose.prod.yml ps
curl -s http://localhost:8001/health
curl -s http://localhost:8002/health
curl -s http://localhost:8003/health
```

3 APIs, 3 Postgres, Prometheus, Grafana,
tudo na rede `devops-network`.

## 3. Fluxo de negócio ponta a ponta

Rode `docs/apresentacao/demo.sh` (ele já cria produto, adiciona ao
carrinho, cria o pedido, avança o status e gera carga leve):

```bash
DEMO_PAUSE=3 ./docs/apresentacao/demo.sh
```

1. **Products** — cria um produto novo (`POST /products`).
2. **Cart** — adiciona esse produto ao carrinho de um usuário demo
   (`POST /cart/{userId}/{productId}`), mostra o carrinho.
3. **Orders** — cria o pedido a partir do carrinho (`POST /orders?userId=`);
   isso valida estoque, debita o produto no Products e limpa o carrinho no
   Cart via chamadas REST inter-serviço.
4. **Orders** — avança o status três vezes: `CREATED → PAID → SHIPPED →
   DELIVERED`.
5. Gera uma carga leve de requisições (inclusive um 404 de propósito) para
   mexer nas métricas.

Alterne para o Swagger UI de um dos serviços (`http://localhost:8001/swagger-ui/index.html`)
e observe os endpoints documentados.

## 4. Observabilidade

Abra:
- `http://localhost:9090` → **Status → Targets**: observe os 3 serviços com
  status `UP`, sendo raspados a cada 15s.
- `http://localhost:3000` (login `admin`/`admin123`) → **Dashboards →
  Microsserviços — Visão Consolidada**: request rate, taxa de erro 5xx,
  latência p95, heap da JVM, pool do HikariCP — os picos da carga gerada no
  passo anterior aparecem aqui.

## 5. CI/CD

No GitHub, aba **Actions**, do repositório.
- Um workflow de CI (`products-ci.yml`, `cart-ci.yml` ou `orders-ci.yml`)
  rodando build + lint + testes + cobertura JaCoCo (mínimo 70%) a cada push/PR.
- Um workflow de CD (`deploy-service.yml` / `deploy-all.yml`) que builda a
  imagem, publica no GHCR e faz deploy via SSH/Kubernetes quando há push em
  `develop`/`main`.

> "Cada serviço tem pipeline independente — um push em `orders/` não dispara
> rebuild de `products` ou `cart`."

## 6. Diferencial: Kubernetes

```bash
ls k8s/
ls k8s/orders/
cat k8s/orders/deployment.yaml
```

- Cada serviço tem `Deployment` + `Service` próprios, banco como
  `StatefulSet` dedicado.
- URLs entre serviços centralizadas num `ConfigMap` compartilhado
  (`k8s/service-urls-configmap.yaml`).
- Credenciais de banco em `Secret`, geradas automaticamente no primeiro
  deploy — `k8s/create-db-secrets.sh`.
- Limites de recursos (CPU/memória) definidos por manifest.
- Deploy automatizado via workflow `k8s-cd.yml`.


## 7. Fechamento

> "Resumindo: microsserviços independentes, testes de integração reais,
> CI/CD automatizado por serviço, observabilidade com Prometheus/Grafana, e
> infraestrutura como código do provisionamento na OCI até o deploy em
> Kubernetes. Repositório e changelog completo no README."

---

## Checklist rápido antes de executar uma demo:

- [ ] `docker compose -f docker-compose.prod.yml ps` → todos `Up (healthy)`
- [ ] `curl localhost:8001/health`, `:8002/health`, `:8003/health` → `200`
- [ ] Grafana acessível em `localhost:3000`, dashboard carregando dados
- [ ] Prometheus com os 3 targets `UP` em `localhost:9090/targets`
- [ ] Abas do navegador prontas: Swagger, Grafana, Prometheus
