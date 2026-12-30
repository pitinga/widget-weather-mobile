# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `79b0fd6` (`v0.7.0`)
- **Objetivo autorizado:** Corrigir o pequeno corte na borda inferior da 8ª linha (`15. Butiá` / `16. Canela`) visível no print da `v0.7.0` (`v0.7.1`).

## Mudanças realizadas (`v0.7.1`)
- `app/build.gradle.kts`: `versionCode = 15`, `versionName = "0.7.1"`.
- `res/layout/widget_list_row.xml`: `row` `2dp → 1.5dp`, `marginTop` `6dp → 5.5dp` (mantendo `card` `7dp`, total `-12dp` nas 8 linhas em relação à `v0.7.0` e `+8dp` em relação à `v0.6.1`).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 25s, **0 warnings** (`testDebugUnitTest` UP-TO-DATE — apenas layout XML e versão alterados).
- Teste visual em aparelho físico Motorola Edge 30 (`v0.7.1`): **NOT RUN**.

## Próximo passo
Instalar a `v0.7.1` por cima da `v0.7.0` e confirmar a borda arredondada da 8ª linha inteira logo acima da barra da legenda.
