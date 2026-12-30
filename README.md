<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.0.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/PostgreSQL-15-316192?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Docker-PostgreSQL-2496ED?style=for-the-badge&logo=docker&logoColor=white" alt="Docker" />
</p>

<h1 align="center">NomismaVault</h1>

<p align="center">
  <strong>API REST para gestão de investimentos pessoais, carteiras e dados de mercado.</strong>
</p>

<p align="center">
  <a href="#-sobre">Sobre</a> •
  <a href="#-recursos">Recursos</a> •
  <a href="#️-tecnologias">Tecnologias</a> •
  <a href="#-como-executar">Como executar</a> •
  <a href="#-testes">Testes</a>
</p>

---

## 📋 Sobre

O **NomismaVault** é um backend para controle de investimentos pessoais. Ele permite organizar carteiras, registrar compras e vendas, acompanhar posições, consolidar patrimônio e calcular P&L sem tornar as operações financeiras dependentes de uma API externa.

As cotações são obtidas pela [Brapi](https://brapi.dev/) por uma fronteira interna com cache, timeout e fallback. SELIC e IPCA são consultados no Banco Central. Cada recurso financeiro pertence ao usuário autenticado por JWT.

> *Nomisma* (νόμισμα) significa “moeda” em grego antigo e está na origem da palavra **numismática**.

## ✨ Recursos

- Cadastro, login e perfil próprio com JWT e BCrypt.
- Carteiras, ativos, categorias, compras e vendas com taxas.
- Posição recalculada por data a partir das transações: compras retroativas, taxas e escritas simultâneas dão o mesmo resultado.
- Dashboard em `/api/v1/me/dashboard` com patrimônio, P&L, carteiras e alertas ativos.
- Alertas de preço avaliados a cada cotação registrada, histórico diário de preços e snapshots de patrimônio.
- Consultas automáticas dimensionadas para o plano gratuito da Brapi, com horários e limites configuráveis.
- Isolamento por usuário: o id vem do token, e a carteira de outra pessoa responde 404.
- Papéis USER e ADMIN: somente ADMIN altera ativos e categorias, que são compartilhados.
- Paginação com contrato estável e erros no padrão `ProblemDetail` (RFC 9457).
- Cotações Brapi com cache, timeout, fallback e tratamento de indisponibilidade, limite e ativo não encontrado.
- Indicadores SELIC e IPCA pelo Banco Central (SGS).
- Carteiras são arquivadas em vez de apagadas, e a auditoria em `/api/v1/me/audit` não pode ser alterada nem no banco.
- Swagger/OpenAPI, coleção Postman, CI e migrations Flyway.

## 🛠️ Tecnologias

| Área              | Tecnologia |
|-------------------| --- |
| Linguagem         | Java 21 |
| Framework         | Spring Boot 4 |
| Segurança         | Spring Security, JWT e BCrypt |
| Persistência      | Spring Data JPA, Hibernate e PostgreSQL 15 |
| Migrações         | Flyway |
| Integrações (api) | Brapi e Banco Central (SGS) |
| Cache             | Caffeine |
| Documentação      | SpringDoc OpenAPI / Swagger UI |
| Testes            | JUnit 5, Mockito, MockMvc e Testcontainers |
| Infraestrutura    | Docker Compose e GitHub Actions |

## 🚀 Como executar

### Com PostgreSQL no Docker

Pré-requisitos: Docker Desktop e Java 21. O Compose sobe somente o banco; a API é executada localmente pela Maven Wrapper.

```bash
git clone https://github.com/davidantasdev/nomisma-vault.git
cd nomisma-vault
cp .env.example .env
```

Ajuste a senha em `.env` e suba o banco:

```bash
docker compose up -d
```

Com o banco `healthy`, inicie a API:

```powershell
.\mvnw.cmd spring-boot:run
```

Após a inicialização:

- API: `http://localhost:8082`
- Swagger UI: `http://localhost:8082/swagger-ui.html`
- Health check: `http://localhost:8082/actuator/health` (falha se o banco cair)
- Métricas Prometheus, com token de ADMIN: `http://localhost:8082/actuator/prometheus`

Para criar o primeiro administrador, defina `ADMIN_EMAIL` e `ADMIN_PASSWORD` (mínimo de 12 caracteres) no `.env`. Uma conta já existente nunca é promovida.

Ao atualizar um banco criado antes da migration V5, inicie a API uma vez com `POSITIONS_REBUILD=true` para recalcular as posições gravadas pela regra antiga. Históricos inválidos aparecem no log e não são alterados.

Em produção, configure `SPRING_PROFILES_ACTIVE=prod` e um `JWT_SECRET` com pelo menos 32 caracteres. O projeto rejeita o segredo padrão nesse perfil.

## 📚 Documentação da API

Com a aplicação em execução, o Swagger UI apresenta os contratos e permite testar autenticação, perfil, carteiras, investimentos, transações, ativos, categorias, alertas, dashboard e dados de mercado.

O fluxo principal é:

1. `POST /api/v1/auth/register` e `POST /api/v1/auth/login`.
2. Configure `Authorization: Bearer <token>`.
3. Crie uma carteira em `POST /api/v1/me/portfolios`.
4. Como ADMIN, cadastre categoria e ativo; como usuário, registre compras ou vendas em `/api/v1/me/portfolios/{portfolioId}/transactions`.
5. Consulte `GET /api/v1/me/dashboard` e gerencie alertas em `/api/v1/me/alerts`.

Para uma apresentação guiada, importe [a coleção Postman](postman/NomismaVault-me.postman_collection.json) e siga o [roteiro de demonstração](docs/DEMO.md).

O login devolve um token de acesso (15 minutos) e um refresh token de uso único. `POST /api/v1/auth/refresh` troca o par e `POST /api/v1/auth/logout` encerra a sessão. Trocar a senha encerra todas as sessões. O Swagger fica desligado no perfil `prod`, salvo com `SWAGGER_ENABLED=true`.

## 🧪 Testes

Execute a suíte automatizada com:

```powershell
.\mvnw.cmd test
```

A suíte cobre autenticação, ownership, compra e venda, saldo insuficiente, exclusão e recálculo de posição, P&L com fallback, alertas, paginação, cache, schedulers e falhas simuladas da Brapi. Nenhum teste normal faz chamadas à Brapi real.

Os testes de integração sobem um PostgreSQL descartável com Testcontainers e aplicam as migrations do Flyway. Por isso, o Docker precisa estar em execução.

## 🏗️ Arquitetura

Veja [módulos, limites e decisões](docs/ARCHITECTURE.md).

O domínio financeiro não depende diretamente da Brapi. `Asset.currentPrice` representa a última cotação conhecida e `PriceHistory` representa snapshots observados pelo NomismaVault, não uma série histórica oficial completa.

## 📄 Licença

Distribuído sob a licença MIT. Consulte [LICENSE](LICENSE) para mais informações.
