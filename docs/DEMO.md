# Demonstração

Requer Docker e Bash (no Windows, use o Git Bash ou o WSL). Não é preciso ter Java.

1. Crie o `.env` e defina `ADMIN_EMAIL` e `ADMIN_PASSWORD` (mínimo de 12 caracteres):

   ```bash
   cp .env.example .env
   ```

2. Suba o banco e a API:

   ```bash
   docker compose --profile app up --build -d
   ```

3. Rode o roteiro com os mesmos valores do `.env`:

   ```bash
   ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD=sua-senha-longa bash scripts/demo.sh
   ```

O [script](../scripts/demo.sh) confere cada resposta e para no primeiro erro. Ele mostra:

- um usuário comum impedido de alterar o catálogo;
- o preço médio certo mesmo com uma compra lançada fora de ordem;
- uma venda maior que a posição sendo recusada;
- um alerta disparado quando o preço é registrado.

Para explorar por conta própria, abra o [Swagger UI](http://localhost:8082/swagger-ui.html).

Essa configuração é só para uso local: sem `JWT_SECRET`, a API usa um segredo público. Em produção, use o perfil `prod`, que o exige.

Para encerrar, use `docker compose --profile app down`. Acrescente `-v` só se quiser apagar também os dados.
