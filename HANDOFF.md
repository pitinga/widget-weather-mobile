# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `437971e` (docs) / `61c80cd` (`v0.10.1`)
- **Objetivo autorizado:** Implementar o layout aprovado em `teste_visual_sem_numeros.md` (sem números, borda superior sobreposta, fontes ampliadas, Opção A em 1 linha nos Próximos 6 Dias, `Sábado`/`Domingo` sem `:`) junto com a correção definitiva do fallback CPTEC-only e busca unificada deduplicada (`v0.11.0`).

## Mudanças realizadas (`v0.11.0`)
- `app/build.gradle.kts`: `versionCode = 29`, `versionName = "0.11.0"`.
- `model/City.kt`: adicionado `hasRainProbability` em `DayForecast`; getters `rainPeriod*` exibem `--%` quando ausente.
- `forecast/ForecastMerger.kt`: preserva ícone da fonte e define `hasRainProbability = false` quando nenhuma fonte fornece chuva numérica.
- `forecast/SnapshotCacheCodec.kt`: serializa/desserializa `hasRainProbability`.
- `forecast/sources/OpenMeteoSource.kt`: retry automático (`maxAttempts = 2`, `retryDelayMs = 450L`) e suporte a `JSONObject` único em `parseBatchJson`.
- `forecast/ForecastAggregator.kt`, `data/WeatherRepository.kt`, `data/WeatherWorker.kt`: novo `fetchAllSnapshots` / `fetchAndCacheAll` deduplicando cidades por `cptecId` em 1 única chamada por fonte.
- `res/drawable/bg_border_cutout.xml`: recorte em 2 tons (`#0B1018` topo `7dp` / `#111824` base).
- `res/layout/widget_list_row.xml`, `widget_city_card.xml`, `widget_six_day_card.xml`: layout com `FrameLayout` + borda deslocada `5.5dp` + título/badge sobrepostos à borda superior + fontes maiores (6 Dias em Opção A `7.3sp` 1 linha) + `Sábado`/`Domingo` sem `:`.
- `widget/WeatherWidgetService.kt`, `widget/SixDayWidgetService.kt`, `ui/MainActivity.kt`: exibem `city.name` (sem número), usam `left_card_slot`/`right_card_slot` e `card_root`, e `"Domingo"` / `"Domingo (Hoje)"` sem `:`.
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `docs/guides/ai-screenshot-review-guide.md`, `CHANGELOG.md`, `HANDOFF.md`: atualizados para `v0.11.0`.
- `test/.../ForecastMergerTest.kt`: +4 testes unitários de regressão.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 1m 10s** (41 actionable tasks: 21 executed, 20 up-to-date).
- JUnit: **30 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.11.0`): **NOT RUN**.

## Próximo passo
Instalar o APK da `v0.11.0` no Motorola Edge 30, tocar em **`↻`** nos widgets e validar:
1. Cards sem números, com título e faixa de temperatura sobrepostos à borda superior (linha colorida visível entre eles), sem truncar `São Francisco de Paula` ou `São José dos Ausentes`.
2. `Sábado` / `Domingo` sem `:`, fontes maiores e 16/7 cidades inteiras sem rolagem nem corte.
3. Mesmo horário e dados idênticos (`CPTEC+Multi`) nos dois widgets após a busca unificada deduplicada (e `M: --% | T: --%` com ícones preservados caso a Open-Meteo esteja fora do ar).
