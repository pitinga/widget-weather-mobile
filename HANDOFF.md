# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `b2f0bce` (`v0.7.3`)
- **Objetivo autorizado:** Corrigir a proporção esticada/vazia das prévias no seletor de widgets do Android reduzindo o preview para `4 × 3` compacto (mantendo redimensionamento livre até tela cheia) e usando cards 100% fiéis ao visual real do widget (`v0.7.4`).

## Mudanças realizadas (`v0.7.4`)
- `app/build.gradle.kts`: `versionCode = 18`, `versionName = "0.7.4"`.
- `res/xml/weather_widget_info.xml` e `res/xml/six_day_widget_info.xml`: `targetCellHeight="3"`, `minHeight="240dp"`, `minResizeHeight="180dp"` (redimensionável `horizontal|vertical`).
- `res/layout/preview_widget_weekend.xml`: 3 linhas (6 cidades) com o layout real completo (ícones `16sp`, `Sábado:`/`Domingo:`, divisor vertical, `% chuva`, bolinhas coloridas na legenda).
- `res/layout/preview_widget_six_day.xml`: 3 cidades com grade real de 6 dias (dia, ícone, `min°-max°`, `% chuva`, divisores verticais e legenda com bolinhas coloridas).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 24s, **0 warnings** (`testDebugUnitTest` UP-TO-DATE — apenas XML e versão alterados).
- Teste visual no seletor de widgets do Motorola Edge 30 (`v0.7.4`): **NOT RUN**.

## Próximo passo
Instalar a `v0.7.4` por cima da `v0.7.3` e validar as prévias compactas `4 × 3` no seletor de widgets do Android.
