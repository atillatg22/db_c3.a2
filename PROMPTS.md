# PROMPTS.md

Registro de uso de IA no trabalho da C3 (MongoDB). Para cada uso: **data**, **quem**, **prompt resumido**, **fonte** e **o que o grupo fez com a resposta**.
O registro da C2 está no repositório da C2.

| Data | Quem | Fonte | Prompt | O que fizemos com a resposta |
|---|---|---|---|---|
| 28/11/2026 | Atilla | Claude (claude.ai) | Analisar o edital da C3 e o projeto da C2, preparar o repositório novo e dividir as tarefas. | Recebemos o repositório inicial com o template de agentes, o rascunho do contrato do MongoDB e a divisão de tarefas. Falta revisar e aprovar. |
| 28/11/2026 | Atilla | Claude Code (Opus 5.5) | Etapa 1: ler o projeto e o edital, apontar divergências e implementar a base MongoDB (driver no executar.sh/pom, nova Conexao, MongoUtil, teste de ping). | Respondemos as dúvidas, aprovamos o plano e revisamos o código. A versão do driver (5.14.0) foi conferida na tabela oficial de compatibilidade com o MongoDB 4.4. O teste rodou contra o biblioteca_teste e o Atilla repetiu com o próprio config. Commit 12e9596 feito pelo Atilla. |
| 28/11/2026 | Atilla | Claude Code (Opus 5.5) | Etapa 2: script migracao.CriarColecoes (lê o PostgreSQL da C2 e recria as coleções com índices; opções --exemplo e --preparar-relacional) e esclarecimento dos campos opcionais no contrato. | Aprovamos o plano e a migration no PostgreSQL da VM, corrigimos a regra dos campos opcionais (valor real; null só quando vazio) e revisamos o código. Testado no biblioteca_teste: totais iguais, índices únicos recusando duplicata, sem duplicar ao rodar de novo. O Atilla repetiu a migração e fez o commit. |
| 28/11/2026 | Atilla | Claude Code (Opus 5.5) | Etapas 3 e 4: ControllerEmprestimo e TelaEmprestimo no MongoDB, sem depender dos controllers do Luiz, e textos do Principal ("documentos"). | Aprovamos o plano e pedimos "disponiveis: N" na escolha do livro. Revisamos o código e conferimos os fluxos pelo stdin (inserir, R2/R3/R4, atualizar exibindo o documento, remover com confirmação) e no mongosh. O Atilla testou o menu à mão e fez o commit. |
