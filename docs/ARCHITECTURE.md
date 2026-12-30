# Arquitetura

NomismaVault é um **monólito modular**: um só processo e um só banco, com limites entre módulos verificados no build.

```mermaid
flowchart TD
  analytics --> portfolio & alerts & marketdata & catalog
  portfolio --> marketdata & catalog & identity
  alerts --> marketdata & catalog & identity
  marketdata --> catalog
```

Todos podem usar `shared` (erros, relógio, escala decimal e paginação), que não contém regra de negócio.

| Módulo | Responsabilidade |
|---|---|
| `identity` | Contas, login e papéis |
| `catalog` | Ativos, categorias e preços observados |
| `marketdata` | Cotações e indicadores externos |
| `portfolio` | Carteiras, transações, posições e auditoria |
| `alerts` | Alertas de preço |
| `analytics` | Dashboard e evolução do patrimônio |

## Regras

- O pacote raiz de cada módulo é sua API. O que está em `internal` só pode ser usado por ele.
- As dependências permitidas estão no `package-info.java` de cada módulo. `ModularityTest` quebra o build em caso de ciclo ou violação.
- Quando a dependência ficaria invertida, o módulo de baixo define um contrato e o de cima o implementa. Exemplo: `catalog` pergunta a `AssetUsage` se um ativo está em uso, sem conhecer carteiras ou alertas.
- Fatos são comunicados por eventos no próprio processo, como `PriceUpdated`, `ClosingPricesUpdated` e `AccountDeleted`.
- `AccountDeleted` roda na mesma transação, porque a exclusão precisa ser completa. `PriceUpdated` roda depois do commit, porque uma falha nos alertas não pode desfazer o preço.

## Como a rentabilidade é calculada

- **TWR** (`timeWeightedReturnPercent`): encadeia os períodos entre movimentações, então aportes não inflam o resultado. Compras entram no início do dia; vendas e proventos, no fim.
- **XIRR** (`annualReturnPercent`): taxa anual que equilibra tudo o que entrou e saiu, pelo ano de 365 dias.
- Cada data usa o último preço conhecido até ela, corrigido por desdobramentos. Sem cotação dos últimos 7 dias, vale o preço mais recente, inclusive o da própria negociação, e o ativo aparece em `estimatedAssets`.
- Um provento pago depois que a carteira foi zerada conta no XIRR e no ganho, mas não no TWR, pois não há valor investido para comparar.

- **CDI e IPCA** vêm do Banco Central (séries 12 e 433) e ficam no banco. O IPCA de um mês parcial conta pelos dias. `coveredUntil` mostra até quando há dado publicado.

## Limite conhecido

`Asset` é uma entidade JPA do catálogo usada diretamente por `portfolio` e `alerts`. Um DTO deixaria o limite mais rígido, mas trocaria joins simples por consultas extras, sem ganho para um único banco.

## Decisões

- [ADR 1: monólito modular](adr/0001-monolito-modular.md)
- [ADR 2: transações como fonte da verdade](adr/0002-transacoes-como-fonte-da-verdade.md)
- [ADR 3: arquivar em vez de excluir](adr/0003-arquivar-em-vez-de-excluir.md)
