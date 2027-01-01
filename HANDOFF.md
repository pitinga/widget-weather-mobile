# Handoff

## Checkpoint atual
- **Data UTC:** 2027-01-01
- **Branch ativa:** `develop` (criada a partir de `main` @ `a20f5dd`)
- **Branch `main`:** mantida intacta em `a20f5dd` (release fechada `v1.0.0` em `83e8a8c` + preparação Play Store `v1.0.1`)
- **Objetivo autorizado:** Registrar o planejamento detalhado do Gerador de Rotas Climáticas (`v1.1.0`) e a etapa de seleção de Skills em `ROADMAP.md`, referenciá-lo em `HANDOFF.md` e isolar o trabalho futuro na branch `develop` mantendo `main` fechada.

## Mudanças realizadas (`branch develop` — planejamento `v1.1.0`)
- Branch `develop` criada a partir de `main` (`a20f5dd`) e publicada em `origin/develop`.
- [`ROADMAP.md`](ROADMAP.md): adicionada seção completa *Planejamento Detalhado — Gerador de Rotas Climáticas (`v1.1.0` • branch `develop`)* cobrindo escopo/restrições sem IA externa, Etapa 0 (auditoria somente leitura de 13 candidatos de Skills com pins e licenças), arquitetura técnica (região por 4 cidades, Convex Hull, catálogo IBGE offline, bloqueio em 2 níveis via Valhalla/OSRM, score climático, MapLibre + OpenFreeMap + anti-colisão), plano em Fases 0 a 6, 5 modos de falha críticos e tabela de decisões **D1–D7** pendentes.
- `HANDOFF.md`: atualizado checkpoint da branch `develop` com referência cruzada para [`ROADMAP.md`](ROADMAP.md) e preservação do plano `v1.0.1`.
- Sem alterações em código-fonte, dependências, workflows ou instalação de skills.

## Estado base herdado de `main` (`v1.0.1` @ `a20f5dd`)
- `app/build.gradle.kts`, `app/proguard-rules.pro`, `AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `.github/workflows/android-play-aab.yml`, `PRIVACY_POLICY.md`, `distribution/whatsnew/whatsnew-pt-BR`, `docs/play-store/*`, `docs/guides/play-store-publishing.md` e [`docs/plans/infrastructure-play-store-release-1.0.1.md`](docs/plans/infrastructure-play-store-release-1.0.1.md) (indexado em `docs/plans/README.md`).
- Verificação prévia da base `a20f5dd`: 30/30 testes JUnit e `bundleRelease` (sem `lintVital*`, devido a `HTTP 429` temporário do Maven Central na VM) concluídos com sucesso.

## Testes e evidências (esta iteração docs-only em `develop`)
- Auditoria de privacidade em `ROADMAP.md` e `HANDOFF.md`: executada via `rg` (resultado na verificação desta entrega).
- Gradle build/testes unitários (`testDebugUnitTest`, `assembleDebug`, `bundleRelease`): **NOT RUN** nesta iteração (somente documentação e criação de branch; nenhum arquivo de código, recurso ou build alterado).
- Execução de workflows no GitHub Actions: **NOT RUN** (zero workflows disparados ao publicar `develop`; `main` mantida intacta em `a20f5dd`).
- Teste visual em aparelho físico Motorola Edge 30 do build R8 `release` (`v1.0.1`): **NOT RUN**.

## Próximo passo
1. **Trilha `develop` — Gerador de Rotas Climáticas (`v1.1.0`):** abrir [`ROADMAP.md`](ROADMAP.md) (seção *Planejamento Detalhado — Gerador de Rotas Climáticas*), revisar e aprovar as decisões **D1–D7**, executar a Etapa 0 (Skills + `docs/plans/feature-weather-route-planner-1.1.0.md` + `docs/specifications/route-planner-spec.md`) e iniciar a Fase 1.
2. **Trilha `main` — Play Store (`v1.0.1`):** retomar por [`docs/plans/infrastructure-play-store-release-1.0.1.md`](docs/plans/infrastructure-play-store-release-1.0.1.md) quando decidir avançar com arquitetura de build/assinatura, rebranding nacional, novo ícone adaptativo AMOLED + banner `1024×500`, validação de `lintVitalRelease`/`.aab` no CI e 1º upload manual no Google Play Console.
