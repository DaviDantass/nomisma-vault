# ADR 1: monólito modular

**Contexto.** As regras estavam espalhadas por camadas técnicas, e qualquer classe podia usar qualquer outra.

**Decisão.** Um monólito dividido por assunto, com limites verificados pelo Spring Modulith nos testes.

**Alternativa descartada.** Microsserviços: trariam rede, implantação e consistência distribuída sem resolver um problema atual.

**Consequência.** Um módulo pode ser extraído no futuro a partir da sua API. Em troca, mudar dependências exige atualizar o `package-info.java`.
