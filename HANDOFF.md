# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `6b2f8ea` (`v0.11.0`)
- **Objetivo autorizado:** Aproveitar o espaço vertical livre visto nas capturas reais da `v0.11.0` (~83dp em 6 Dias, ~73dp em Fim de Semana) para exibir `Manhã:` e `Tarde:` um embaixo do outro nos dois widgets e na prévia do app (`v0.11.1`).

## Mudanças realizadas (`v0.11.1`)
- `app/build.gradle.kts`: `versionCode = 30`, `versionName = "0.11.1"`.
- `model/City.kt`: adicionado `rainPeriodLabeledStacked` em `DayForecast` (`Manhã: XX%\nTarde: YY%` / `--%`).
- `widget/WeatherWidgetService.kt`, `widget/SixDayWidgetService.kt`, `ui/MainActivity.kt`: usam `rainPeriodLabeledStacked` e fallback `"Manhã: --%\nTarde: --%"`.
- `widget/WeatherWidgetProvider.kt`, `widget/SixDayWidgetProvider.kt`, `res/layout/widget_weather_grid.xml`: removida a legenda redundante `Chuva M: Manhã | T: Tarde`.
- `res/layout/widget_list_row.xml`, `widget_city_card.xml`: chuva empilhada em 2 linhas (`8.8sp`, `lineSpacingMultiplier="1.05"`), divisória `50dp` e padding vertical ajustado (`0.5dp` linha / `8.5dp` topo / `4dp` base).
- `res/layout/widget_six_day_card.xml`: chuva empilhada em 2 linhas (`8.2sp` `sans-serif-condensed`, `lineSpacingMultiplier="1.02"`), divisórias `58dp` e padding vertical ajustado (`8.5dp` topo / `4.5dp` base).
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `docs/guides/ai-screenshot-review-guide.md`, `CHANGELOG.md`, `HANDOFF.md`: atualizados para `v0.11.1`.
- `test/.../WeatherParserTest.kt`, `test/.../ForecastMergerTest.kt`: asserções para `rainPeriodLabeledStacked`.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 1m 15s** (41 actionable tasks: 20 executed, 21 up-to-date).
- JUnit: **30 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.11.1`): **NOT RUN**.

## Próximo passo
Instalar o APK da `v0.11.1` no Motorola Edge 30 e validar:
1. `Manhã: XX%` e `Tarde: YY%` empilhados e legíveis nos dois widgets sem quebra nem corte.
2. Todas as 16 cidades (Fim de Semana) e 7 cidades (Próximos 6 Dias) visíveis inteiras sem rolagem e com folga acima do rodapé.
3. Rodapé simplificado sem `Chuva M: Manhã | T: Tarde`.
