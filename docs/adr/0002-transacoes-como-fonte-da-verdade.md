# ADR 2: transações como fonte da verdade

**Contexto.** Quantidade e preço médio eram ajustados a cada compra ou venda. Uma compra lançada com data antiga gerava um preço médio errado.

**Decisão.** `PositionCalculator` recalcula a posição a partir de todas as transações do ativo, em ordem de data. A posição gravada é só um resultado que pode ser refeito.

**Alternativa descartada.** Corrigir o ajuste incremental: datas retroativas e exclusões exigiriam casos especiais.

**Consequência.** Cada escrita lê o histórico do ativo naquela carteira e trava a carteira. O custo é aceitável para o volume de uma pessoa.
