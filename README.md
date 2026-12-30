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
  <a href="#recursos">Recursos</a> •
  <a href="#como-executar">Como executar</a> •
  <a href="#como-usar-a-api">API</a> •
  <a href="#arquitetura">Arquitetura</a> •
  <a href="#qualidade">Qualidade</a>
</p>

---

## Sobre

O **NomismaVault** é um backend para acompanhar investimentos pessoais: registra compras, vendas e proventos, calcula posições e lucro, e compara a rentabilidade com o CDI e o IPCA.

As transações são a fonte da verdade, e as posições são sempre recalculadas a partir delas. Se um provedor de cotações cair, as carteiras continuam disponíveis com o último preço conhecido.

> *Nomisma* (νόμισμα) significa “moeda” em grego antigo e está na origem da palavra **numismática**.

## Recursos

### Investimentos

- Carteiras, compras e vendas com taxas, e lucro ou prejuízo por posição.
- Posição recalculada por data a partir das transações: compras retroativas e escritas simultâneas dão o mesmo resultado.
- Lucro realizado por venda, ativo e período, inclusive de posições encerradas.
- Dividendos, JCP e rendimentos, com imposto retido e totais por mês e ativo.
- Desdobramentos e grupamentos aplicados a todas as carteiras, mesmo quando registrados depois.
- Rentabilidade por TWR e XIRR comparada ao CDI e ao IPCA, com aviso quando um preço é estimado.
- Dashboard, histórico diário de preços e evolução do patrimônio.
- Alertas avaliados a cada preço registrado, com disparo único.

### Segurança

- Tokens de acesso curtos, refresh token de uso único, logout e limite de tentativas de login.
- Isolamento por usuário: o id vem do token, e a carteira de outra pessoa responde 404.
- Papéis USER e ADMIN: só ADMIN altera ativos e categorias, que são compartilhados.
- Carteiras são arquivadas, e o banco recusa mudanças na auditoria.

### Operação

- Cotações da Brapi e indicadores do Banco Central com cache, timeout, nova tentativa e circuit breaker.
- Consultas automáticas dimensionadas para o plano gratuito da Brapi, com horários e limites configuráveis.
- Health check com banco, métricas Prometheus, id por requisição e logs em JSON no perfil `prod`.
- Erros no padrão `ProblemDetail` (RFC 9457) e paginação com contrato estável.

## Como executar

### Tudo em contêineres

Requer só Docker. Siga a [demonstração](docs/DEMO.md): ela sobe o banco e a API e percorre o fluxo principal conferindo cada resposta.

### Para desenvolver

Requer Docker e Java 21.

```bash
git clone https://github.com/DaviDantass/nomisma-vault.git
cd nomisma-vault
cp .env.example .env          # ajuste a senha
docker compose up -d          # sobe só o PostgreSQL
./mvnw spring-boot:run        # no Windows: .\mvnw.cmd spring-boot:run
```

| Endereço | O que é |
|---|---|
| `http://localhost:8082/swagger-ui.html` | Documentação interativa |
| `http://localhost:8082/actuator/health` | Saúde da API e do banco |
| `http://localhost:8082/actuator/prometheus` | Métricas, com token de ADMIN |

### Configuração

| Variável | Uso |
|---|---|
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Criam o primeiro administrador; a senha exige 12 caracteres. Contas existentes nunca são promovidas. |
| `BRAPI_API_TOKEN` | Token da Brapi, necessário para a maioria dos ativos. |
| `SPRING_PROFILES_ACTIVE=prod` | Exige `JWT_SECRET` com 32 caracteres ou mais, usa logs em JSON e desliga o Swagger. |
| `FORWARD_HEADERS_STRATEGY=native` | Necessária atrás de um proxy reverso confiável. |
| `POSITIONS_REBUILD=true` | Use uma vez ao atualizar um banco anterior à migration V5, para recalcular as posições. |

As demais opções estão em [application.properties](src/main/resources/application.properties).

## Como usar a API

1. Crie a conta em `POST /api/v1/auth/register` e entre em `POST /api/v1/auth/login`.
2. Envie `Authorization: Bearer <token>` nas demais chamadas.
3. Crie uma carteira em `POST /api/v1/me/portfolios`.
4. Registre compras e vendas em `/api/v1/me/portfolios/{id}/transactions`. Os ativos são cadastrados por um ADMIN.
5. Consulte os resultados:

| Rota | Resultado |
|---|---|
| `GET /api/v1/me/dashboard` | Patrimônio consolidado |
| `GET /api/v1/me/portfolios/{id}/performance` | TWR, XIRR, CDI, IPCA e retorno real |
| `GET /api/v1/me/portfolios/{id}/realized-profit` | Lucro das vendas |
| `GET /api/v1/me/portfolios/{id}/incomes/summary` | Proventos por mês e ativo |
| `GET /api/v1/me/portfolios/{id}/evolution` | Patrimônio dia a dia |

O token de acesso dura 15 minutos. `POST /api/v1/auth/refresh` troca o refresh token, que vale uma única vez, por um novo par; `POST /api/v1/auth/logout` encerra a sessão. Trocar a senha encerra todas as sessões.

Há também uma [coleção Postman](postman/NomismaVault-me.postman_collection.json).

## Arquitetura

Monólito modular com limites verificados no build. Os módulos conversam por contratos pequenos e eventos no próprio processo. Veja o [diagrama, as regras e as ADRs](docs/ARCHITECTURE.md).

| Decisão | Ganho | Custo aceito |
|---|---|---|
| Monólito modular, verificado no build | Limites claros sem rede entre serviços | Um só deploy para tudo |
| Posição derivada das transações | Resultado sempre refazível | Lê o histórico do ativo a cada escrita |
| Eventos no próprio processo, sem broker | Módulos desacoplados e simples de operar | Um alerta perdido espera a próxima cotação |
| PostgreSQL real nos testes | Migrations, travas e triggers testadas de verdade | Os testes exigem Docker |
| Limite de login em memória | Nenhuma infraestrutura extra | Vale por instância |

### Tecnologias

| Área | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.1 |
| Segurança | Spring Security, JWT e BCrypt |
| Persistência | Spring Data JPA, Hibernate e PostgreSQL 15 |
| Migrações | Flyway |
| Integrações | Brapi e Banco Central (SGS) |
| Módulos | Spring Modulith |
| Resiliência | Resilience4j e Caffeine |
| Observabilidade | Actuator, Micrometer e Prometheus |
| Documentação | SpringDoc OpenAPI / Swagger UI |
| Testes | JUnit 5, Mockito, MockMvc, Testcontainers e JaCoCo |
| Infraestrutura | Docker, GitHub Actions e Grype |

### Fontes de dados

- **[Brapi](https://brapi.dev/):** cotações. No plano gratuito, elas chegam com atraso de cerca de 30 minutos.
- **[Banco Central](https://dadosabertos.bcb.gov.br/):** SELIC, CDI e IPCA.

O histórico de preços guarda o que a aplicação observou a cada dia; não é uma série oficial. O projeto não é recomendação de investimento.

## Qualidade

```bash
./mvnw verify        # Linux e macOS
.\mvnw.cmd verify    # Windows
```

O comando confere formatação, limites entre módulos, testes e cobertura mínima de 75% das linhas. O relatório fica em `target/site/jacoco/index.html`.

Os testes de integração sobem um PostgreSQL descartável com Testcontainers, por isso o Docker precisa estar em execução. Nenhum teste chama a Brapi ou o Banco Central.

No CI, a imagem Docker também é construída, exercitada pelo [roteiro de demonstração](docs/DEMO.md) e recusada se tiver vulnerabilidade alta ou crítica com correção disponível.

## Licença

Distribuído sob a licença MIT. Consulte [LICENSE](LICENSE) para mais informações.
