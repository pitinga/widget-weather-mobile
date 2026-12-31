# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `7634ab7` (`v0.11.1`)
- **Objetivo autorizado:** Aumentar o espaçamento interno entre o nome da cidade e `Sábado`/`Domingo` e entre `Tarde:` e a borda inferior nos dois widgets e na prévia do app, mantendo todas as cidades sem rolagem nem corte (`v0.11.2`).

## Mudanças realizadas (`v0.11.2`)
- `app/build.gradle.kts`: `versionCode = 31`, `versionName = "0.11.2"`.
- `res/layout/widget_list_row.xml`, `widget_city_card.xml`: `paddingTop` `8.5dp` → `11.5dp`, `paddingBottom` `4dp` → `6.5dp`, removidas margens `1.5dp` redundantes acima do bloco ícone+temp e chuva, e divisórias `50dp` → `48dp`.
- `res/layout/widget_six_day_card.xml`: `paddingTop` `8.5dp` → `11.0dp`, `paddingBottom` `4.5dp` → `6.5dp`, removida margem `1dp` acima de `d0_icon`..`d5_icon`, margem de `d0_rain`..`d5_rain` `2dp` → `1dp`, e divisórias `58dp` → `56dp`.
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `docs/guides/ai-screenshot-review-guide.md`, `CHANGELOG.md`, `HANDOFF.md`: atualizados para `v0.11.2`.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 42s** (41 actionable tasks: 19 executed, 22 up-to-date).
- JUnit: **30 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.11.2`): **NOT RUN**.

## Próximo passo
Instalar o APK da `v0.11.2` no Motorola Edge 30 e validar:
1. Espaço mais confortável entre o nome da cidade e `Sábado`/`Domingo` (e cabeçalho dos dias nos 6 Dias).
2. Espaço mais confortável entre `Tarde:` e a linha inferior nos dois widgets.
3. Todas as 16 cidades (Fim de Semana) e 7 cidades (Próximos 6 Dias) visíveis inteiras sem rolagem e com folga acima do rodapé (~12dp+ estimados).
