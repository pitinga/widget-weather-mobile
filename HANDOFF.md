# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `292962c` (`v0.10.0`)
- **Objetivo autorizado:** Corrigir todos os itens identificados na auditoria detalhada das capturas da `v0.10.0` (inversão de severidade `⛈️` vs `🌧️`, ausência de `☀️` em dias secos, acoplamento residual de `sourcesLabel`, clique inoperante nos cards, truncamento de nomes longos no Fim de Semana e padronização `M: XX% | T: YY%` + `°C` nos dois widgets) em `v0.10.1`.

## Mudanças realizadas (`v0.10.1`)
- `app/build.gradle.kts`: `versionCode = 28`, `versionName = "0.10.1"`.
- `forecast/sources/OpenMeteoSource.kt`: `hourly=precipitation_probability,weather_code` + `resolveConsensusCondition` usando a mediana diurna (`06h–17h`) entre ECMWF, GFS e ICON.
- `forecast/ForecastMerger.kt` & `data/WeatherParser.kt`: `⛈️` (`STORM`) restrito a `≥ 75%` (`45%–74%` sempre `🌦️`); promoção a `☀️` (`CLEAR`) quando risco diurno `≤ 10%` com sinal de céu limpo (sem sobrescrever `☁️`/`🌫️`).
- `forecast/sources/CptecSource.kt` & `data/CptecParser.kt`: sigla `"ps"` (*predomínio de sol*) mapeada para `CLEAR` (`☀️`).
- `model/City.kt`, `widget/WeatherWidgetProvider.kt`, `widget/SixDayWidgetProvider.kt`, `ui/MainActivity.kt`: removido `compactSources` e default `"Open-Meteo"`; adicionado `setPendingIntentTemplate` abrindo `MainActivity` na aba correspondente via `EXTRA_INITIAL_TAB`.
- `res/layout/widget_list_row.xml` & `res/layout/widget_city_card.xml`: títulos em `sans-serif-condensed` `11.0sp` bold e `paddingLeft/Right="6dp"` para evitar truncamento em `São Francisco de Paula` e `São José dos Ausentes`.
- `res/layout/widget_six_day_card.xml` & `widget/SixDayWidgetService.kt`: formato unificado `M: XX% | T: YY%` (`7.3sp` `sans-serif-condensed`, `letterSpacing="-0.02"`, `paddingLeft/Right="1.5dp"`) e temperaturas `min°-max°C` (`9.3sp` `sans-serif-condensed`).
- `res/layout/activity_main.xml` & `forecast/sources/SourceHttpClient.kt`: versão atualizada para `v0.10.1`.
- `test/.../ForecastMergerTest.kt` & `CptecParserTest.kt`: +2 testes de regressão cobrindo Porto Alegre (`74%` vs `76%`), Butiá (`≤ 10%` sol pleno), consenso diurno multi-modelo e sigla `"ps"`.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 58s** (41 actionable tasks: 20 executed, 21 up-to-date).
- JUnit: **26 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 5, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.10.1`): **NOT RUN**.

## Próximo passo
Instalar o APK da `v0.10.1` no Motorola Edge 30, tocar em `↻` nos dois widgets e validar:
1. `4. São Francisco de Paula` e `16. São José dos Ausentes` sem truncamento no Fim de Semana.
2. `1. Porto Alegre Ter 05 (74%)` com `🌦️` (nunca `⛈️` acima de `Seg 04 76% 🌧️`) e dias secos `≤ 10%` exibindo `☀️`.
3. Padronização `M: XX% | T: YY%` e `min°-max°C` nos dois widgets com folga lateral entre as divisórias de 6 Dias, e abertura do app na aba certa ao tocar em um card.
