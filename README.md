<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/PostgreSQL-15-316192?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white" alt="Docker" />
  <a href="https://github.com/DaviDantass/nomisma-vault/actions"><img src="https://img.shields.io/github/actions/workflow/status/DaviDantass/nomisma-vault/ci.yml?branch=main&style=for-the-badge&label=CI" alt="CI" /></a>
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

As cotações são obtidas pela [Brapi](https://brapi.dev/) por uma fronteira interna com cache, timeout e fallback. SELIC, CDI e IPCA vêm do Banco Central. Cada recurso financeiro pertence ao usuário autenticado por JWT.

> *Nomisma* (νόμισμα) significa “moeda” em grego antigo e está na origem da palavra **numismática**.

## ✨ Recursos

**Investimentos**
- Carteiras, compras e vendas com taxas, e lucro ou prejuízo por posição.
- Posição recalculada por data a partir das transações: compras retroativas e escritas simultâneas dão o mesmo resultado.
- Lucro realizado por venda, ativo e período, inclusive de posições encerradas.
- Dividendos, JCP e rendimentos, com imposto retido e totais por mês e ativo.
- Desdobramentos e grupamentos aplicados a todas as carteiras, mesmo quando registrados depois.
- Rentabilidade por TWR e XIRR comparada ao CDI e ao IPCA, com aviso quando um preço é estimado.
- Dashboard, histórico diário de preços e evolução do patrimônio.
- Alertas avaliados a cada preço registrado, com disparo único.

**Segurança**
- Tokens de acesso curtos, refresh token de uso único, logout e limite de tentativas de login.
- Isolamento por usuário: o id vem do token, e a carteira de outra pessoa responde 404.
- Papéis USER e ADMIN: só ADMIN altera ativos e categorias, que são compartilhados.
- Carteiras são arquivadas, e o banco recusa mudanças na auditoria.

**Operação**
- Cotações da Brapi e indicadores do Banco Central com cache, timeout, nova tentativa e circuit breaker.
- Consultas automáticas dimensionadas para o plano gratuito da Brapi, com horários e limites configuráveis.
- Health check com banco, métricas Prometheus, id por requisição e logs em JSON no perfil `prod`.
- Erros no padrão `ProblemDetail` (RFC 9457) e paginação com contrato estável.

## 🧭 Decisões e trade-offs

| Decisão | Ganho | Custo aceito |
|---|---|---|
| Monólito modular, verificado no build | Limites claros sem rede entre serviços | Um só deploy para tudo |
| Posição derivada das transações | Resultado sempre refazível | Lê o histórico do ativo a cada escrita |
| Eventos no próprio processo, sem broker | Módulos desacoplados e simples de operar | Um alerta perdido espera a próxima cotação |
| PostgreSQL real nos testes | Migrations, travas e triggers testadas de verdade | Os testes exigem Docker |
| Limite de login em memória | Nenhuma infraestrutura extra | Vale por instância |

Detalhes em [arquitetura e ADRs](docs/ARCHITECTURE.md).

## 🛠️ Tecnologias

| Área              | Tecnologia |
|-------------------| --- |
| Linguagem         | Java 21 |
| Framework         | Spring Boot 4.1 |
| Segurança         | Spring Security, JWT e BCrypt |
| Persistência      | Spring Data JPA, Hibernate e PostgreSQL 15 |
| Migrações         | Flyway |
| Integrações (api) | Brapi e Banco Central (SGS) |
| Módulos           | Spring Modulith |
| Resiliência       | Resilience4j e Caffeine |
| Observabilidade   | Actuator, Micrometer e Prometheus |
| Documentação      | SpringDoc OpenAPI / Swagger UI |
| Testes            | JUnit 5, Mockito, MockMvc, Testcontainers e JaCoCo |
| Infraestrutura    | Docker, GitHub Actions e Grype |

## 🚀 Como executar

### Com PostgreSQL no Docker

Pré-requisitos: Docker Desktop e Java 21. Por padrão, o Compose sobe somente o banco, e a API roda pela Maven Wrapper. Para subir tudo em contêineres, siga a [demonstração](docs/DEMO.md).

```bash
git clone https://github.com/DaviDantass/nomisma-vault.git
cd nomisma-vault
cp .env.example .env
```

Ajuste a senha em `.env` e suba o banco:

```bash
docker compose up -d
```

Com o banco `healthy`, inicie a API:

```bash
./mvnw spring-boot:run        # Linux e macOS
.\mvnw.cmd spring-boot:run    # Windows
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

Para uma apresentação guiada, importe [a coleção Postman](postman/NomismaVault-me.postman_collection.json) e rode o [roteiro de demonstração](docs/DEMO.md).

O login devolve um token de acesso (15 minutos) e um refresh token de uso único. `POST /api/v1/auth/refresh` troca o par e `POST /api/v1/auth/logout` encerra a sessão. Trocar a senha encerra todas as sessões. O Swagger fica desligado no perfil `prod`, salvo com `SWAGGER_ENABLED=true`.

## 🧪 Testes

```bash
./mvnw verify        # Linux e macOS
.\mvnw.cmd verify    # Windows
```

O comando confere formatação, limites entre módulos, testes e cobertura mínima de 75% das linhas. O relatório fica em `target/site/jacoco/index.html`.

Os testes de integração sobem um PostgreSQL descartável com Testcontainers, por isso o Docker precisa estar em execução. Nenhum teste chama a Brapi ou o Banco Central.

No CI, a imagem Docker também é construída, exercitada pelo [roteiro de demonstração](docs/DEMO.md) e recusada se tiver vulnerabilidade alta ou crítica com correção disponível.

## 🏗️ Arquitetura

Veja [módulos, limites e decisões](docs/ARCHITECTURE.md).

O domínio financeiro não depende diretamente da Brapi. `Asset.currentPrice` representa a última cotação conhecida e `PriceHistory` representa snapshots observados pelo NomismaVault, não uma série histórica oficial completa.

## 📄 Licença

Distribuído sob a licença MIT. Consulte [LICENSE](LICENSE) para mais informações.
