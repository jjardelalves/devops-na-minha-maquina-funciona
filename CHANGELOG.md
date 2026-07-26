# Changelog

O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e o projeto adota [Conventional Commits](https://www.conventionalcommits.org/pt-br/).

Gerado a partir do histórico real de commits (`git log`) e das tags `v0.1.0-entrega1` a `v0.6.0-entrega6`. Nenhuma entrada abaixo foi inventada; commits sem tipo Conventional Commits reconhecível aparecem em "Outros".



## [v0.6.0-entrega6] — 2026-07-26 — Diferencial: Kubernetes

### Adicionado
- Manifests Kubernetes para products, cart, orders, Prometheus e Grafana (`ec94f77`, `6f2b6ca`, `0debc2f`, `d2736e3`, `0aaffed`)
- Provisionamento k3s e workflow de deploy via Kubernetes (`0a4e980`)
- Credenciais de banco movidas para Kubernetes Secrets, com limites de recursos definidos por API (`bb6ec86`)
- Geração automática de credenciais de banco no primeiro deploy k3s (`1ae31e8`)

### Corrigido
- Leitura da URL do products-service a partir de variável de ambiente no cart (`df70a64`)
- Fim do versionamento de secrets em texto plano; criação passou a ser imperativa (`f2ac35c`)

### Alterado
- Centralização das URLs entre serviços em um ConfigMap compartilhado (`1602706`)

### Documentação
- Seção de deploy Kubernetes no README e ajuste do diagrama de infraestrutura (`abd9149`)

### Manutenção
- Padronização de nomes dos manifests por pasta de serviço (`26aa606`, `f01dfc3`)
- Limites de recursos para Prometheus e Grafana (`6f44d2d`)

## [v0.5.0-entrega5] — 2026-07-20 — Entrega 5 (Monitoramento)

### Adicionado
- Coleta de métricas Prometheus em todos os serviços (`c5e56ab`)
- Grafana com datasource provisionado e dashboard consolidado (`580b3b5`)
- Histogramas de latência HTTP para métricas de percentil (`387df57`)
- Provisionamento da configuração do Grafana na VM via Ansible (`e1c13e7`)

### Corrigido
- Condição de corrida entre API e banco do products ao subir os serviços (`ade684d`)
- Suporte a requisições PATCH no RestTemplate de orders (`0ff61c8`)
- Carregamento do `application.properties` de orders e remoção de dependência duplicada do cart (`adda95c`)

### Documentação
- Documentação do dashboard Grafana e acesso no README (`0c51868`)
- Atualização de texto do README (`227ca67`)
- Instruções de autenticação no GHCR adicionadas ao README (`2b82d05`)

### Manutenção
- `docker-compose.prod.yml` para orquestração raiz dos serviços (`fbb8ac9`)
- Remoção de exemplo de ambiente e configurações de CI/CD não usadas (`c362734`)
- Workflows de CI atualizados com paths adicionais e etapas de build Docker (`942605f`)
- `.gitignore` para dependências de projeto e configurações de IDE (`fcd0277`)

## [v0.4.0-entrega4] — 2026-06-29 — Entrega 4 (IaC)

### Adicionado
- Provisionamento de infraestrutura na OCI via Terraform (`45dcd4f`, `cf2656d`)
- Role Ansible para configuração da VM da aplicação (`ed4ceb5`, `f0b394d`)
- Workflow reutilizável de deploy por serviço e bootstrap de deploy coordenado (`d5f7f7a`, `850ebc1`)

### Corrigido
- Shape de compute ajustado para contornar falta de capacidade na OCI (`a83bfeb`)
- Tratamento de artefato de estado ausente na primeira execução do Terraform (`3145765`)
- Trigger do workflow de Terraform ajustado para rodar em mudanças no pipeline (`3cc219c`)
- Deploys de serviço restritos a `main`/disparo manual (`96676d8`)

### Alterado
- Padronização das imagens de serviço no GHCR e deploy via workflow reutilizável para products, cart e orders (`2d3ffa9`, `7f9ab58`, `dfba869`, `77bc63b`)
- Deploy a partir de `develop` e disparo manual usando imagens `:latest` (`89df99f`)
- Trigger do workflow de Terraform em pushes para `develop` (`3ce1868`)

### Documentação
- Documentação de provisionamento, configuração Ansible, deploy e arquitetura de infraestrutura (`12b1705`)

### Manutenção
- `.gitignore` atualizado para incluir arquivos de estado do Terraform e segredos (`524717a`)
- Remoção de variáveis não usadas na configuração do Terraform (`5fb5be6`)

## [v0.3.0-entrega-3] — 2026-06-15 — Entrega 3 (CD + Containers)

### Adicionado
- Pipeline de CD com build de imagem Docker e deploy via SSH para orders (`d2a8beb`)
- Healthcheck para o serviço de banco do cart (`beeb291`)
- Etapas de build e deploy Docker no workflow de CI/CD (`0022e07`)
- Workflow de CD para products e atualização do Makefile (`1470e2f`)
- Docker Compose raiz para orquestrar todos os serviços (`a4407c0`)
- Documentação da estratégia de deploy no README (`d613495`)

### Corrigido
- Diversos ajustes no deploy via SSH: nomes de secrets, versão da action `appleboy/ssh-action`, runner self-hosted, branch dinâmica, porta do servidor, condição de deploy incluindo `develop` (`c294598`, `40754d6`, `cda9404`, `6c54f17`, `b3b1b1b`, `b66d503`, `a066b62`, `0d69207`, entre outros)

### Alterado
- Substituição de comandos `make` por comandos de rede e compose Docker no deploy via SSH (`e8cb755`)

## [v0.2.0-entrega2] — 2026-05-25 — Entrega 2 (CI)

### Adicionado
- Workflows de CI dedicados para products, cart e orders (`c9f2035`, `ff9247d`, `999780a`)
- Configuração do Checkstyle (`eb17822`)
- Plugin e verificação de cobertura JaCoCo, com relatório no CI (`c026730`, `266465c`, `9fcace0`, `09ec63e`)
- Restrição do pipeline de CI às branches `main` e `develop` (`e41ca3c`)

### Testes
- Testes unitários e de integração abrangentes para products, cart e orders (`2f46a75`, `51cd46d`, `0a1c2be`, `876146e`, `345467c`, `cd96fa2`, `41bf4a8`, `1f7a104`)
- Relatórios de cobertura JaCoCo (`0829dcb`)

### Corrigido
- Configuração do H2 para evitar erros de conexão nos testes (`1c98907`)
- Porta do host do Postgres revertida para 5434 (`7cfacfb`)

### Alterado
- Padronização dos arquivos de orders para inglês (`9b87bc9`)
- Atualização do endpoint de estoque de products para usar PATCH (`2df8286`)

## [v0.1.0-entrega1] — 2026-05-11 — Entrega 1 (Fundamentos + Versionamento)

### Adicionado
- Arquitetura MVC inicial (controllers, services, repositories, models, DTOs) para products (`0c8f53e`)
- Health check, modelo e repositório de produto, DTO, controller e service (`4b02c31`, `39e555b`, `6807596`, `9ee1e26`)
- Configuração Docker inicial (`c1191bf`)
- Modelo de dados enriquecido para itens de carrinho, suporte Docker multi-stage e banco Postgres dedicado (`325b71d`, `789c0b0`)
- Lógica de serviço do cart com roteamento hierárquico via enum, controllers REST de cart e health (`dc4dbc9`, `6735d2b`)
- Modelos e DTOs de domínio, infraestrutura de comunicação entre serviços, fluxo de criação de pedido, atualização de status, listagens, persistência JPA com Postgres e health check para orders (`ef0c2a1`, `06c1c48`, `11b34ef`, `9a4291e`, `8172eb9`, `e1978d6`, `721f237`)

### Testes
- Testes unitários e configuração do perfil de teste H2 para cart (`8d59db6`)
- Testes de integração para os endpoints REST (`35a9d19`)

### Corrigido
- Ajustes na arquitetura inicial e nas dependências (`f717b32`, `1332d63`)
- Products e cart unidos à mesma rede Docker para comunicação entre serviços (`b458a35`)
- Finalização da configuração do Docker Compose (`37769e0`)
- Troca de PUT por PATCH (`4f5dece`)

### Documentação
- Atualização do README (`7a8e087`)
