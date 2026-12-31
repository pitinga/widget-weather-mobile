# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `db3c1de` (`v0.11.2`)
- **Objetivo autorizado:** Reduzir o espaço entre linhas de cards, reinvestir o ganho dentro dos cards para melhorar a leitura e eliminar o truncamento de `São Francisco de Paula` (`v0.11.3`).

## Mudanças realizadas (`v0.11.3`)
- `app/build.gradle.kts`: `versionCode = 32`, `versionName = "0.11.3"`.
- `res/layout/widget_list_row.xml`, `widget_city_card.xml`: removido espaçamento externo `0.5dp`/`0.5dp` entre linhas; `paddingTop` `11.5dp` → `12.2dp`, `paddingBottom` `6.5dp` → `7.2dp`, chuva `8.8sp` → `9.1sp`, divisórias `48dp` → `49dp`; cabeçalho ajustado (`paddingLeft`/`Right` `7dp` → `6dp`, título/badge `3dp` → `2dp`, badge `marginStart` `3dp` → `2dp`, título `letterSpacing="-0.02"` mantendo `11.0sp`).
- `res/layout/widget_six_day_card.xml`: `card_root` `1.5dp`/`1.5dp` → `0.5dp`/`0dp`; `paddingTop` `11.0dp` → `12.5dp`, `paddingBottom` `6.5dp` → `7.5dp`, chuva `marginTop` `1dp` → `1.5dp`, `lineSpacingMultiplier` `1.02` → `1.08` (mantendo `8.2sp`), divisórias `56dp` → `58dp`.
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `docs/guides/ai-screenshot-review-guide.md`, `CHANGELOG.md`, `HANDOFF.md`: atualizados para `v0.11.3`.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 57s** (41 actionable tasks: 19 executed, 22 up-to-date).
- JUnit: **30 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.11.3`): **NOT RUN**.

## Próximo passo
Instalar o APK da `v0.11.3` no Motorola Edge 30 e validar:
1. `São Francisco de Paula` completo sem `...` no Fim de Semana.
2. Menos espaço entre linhas e maior respiro/leitura interna (`9.1sp` no Fim de Semana, `lineSpacingMultiplier="1.08"` nos 6 Dias).
3. Todas as 16 cidades (Fim de Semana) e 7 cidades (Próximos 6 Dias) visíveis inteiras sem rolagem nem corte (~6dp+ livres no Fim de Semana e ~10dp+ nos 6 Dias).
