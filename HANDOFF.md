# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `3f64aba` (`v0.8.0`)
- **Objetivo autorizado:** Corrigir o esticamento vertical dos cards nas prévias do seletor de widgets usando `layout_height="wrap_content"` por card (em vez de `layout_weight="1"`), mantendo 3 linhas baixas e justas ao conteúdo em `4 × 2` (`v0.8.1`).

## Mudanças realizadas (`v0.8.1`)
- `app/build.gradle.kts`: `versionCode = 20`, `versionName = "0.8.1"`.
- `res/layout/preview_widget_weekend.xml` e `res/layout/preview_widget_six_day.xml`: cards envoltos em container `0dp/weight=1`, mas cada card agora com `layout_height="wrap_content"` (3 linhas / 6 cidades em Fim de Semana e 3 cidades em 6 Dias, sem espaço preto sobrando dentro de nenhum card).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 27s (`testDebugUnitTest` UP-TO-DATE — apenas XML de prévias e versão alterados).
- Teste visual no seletor de widgets do Motorola Edge 30 (`v0.8.1`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.8.1.apk` por cima da `v0.8.0` e validar as 3 linhas compactas com altura justa nas prévias do seletor.
