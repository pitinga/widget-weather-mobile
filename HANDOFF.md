# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `860417c` (`v0.4.1`)
- **Objetivo autorizado:** Implementar o segundo widget nativo (**`Clima RS — Próximos 6 Dias`**, 1 cidade por linha, temperaturas lado a lado `21°-26°`, rolável `ListView`) com **duas listas de cidades totalmente independentes** (`Lista FDS` e `Lista 6 Dias`) (`v0.5.0`).

## Mudanças realizadas (`v0.5.0`)
- `model/City.kt`: adicionados `WidgetListType` (`WEEKEND`, `SIX_DAY`), `NamedDayForecast`, `MultiDayCityForecast` e `MultiDayWeatherSnapshot`.
- `data/CityStore.kt`: duas chaves independentes (`selected_cities` preservada para FDS e `selected_cities_6d` para 6 dias).
- `data/WeatherParser.kt`: `shortDayLabelPtBr`, `parseMultiDayBatchResponse` e `extractMultiDayRangeLabel`.
- `data/WeatherRepository.kt` e `data/WeatherWorker.kt`: caches separados e sincronização de ambos os widgets.
- `widget/SixDayWidgetProvider.kt`, `widget/SixDayWidgetService.kt`, `res/layout/widget_six_day_card.xml`, `res/xml/six_day_widget_info.xml`, `AndroidManifest.xml`, `res/values/strings.xml`.
- `ui/MainActivity.kt`, `res/layout/activity_main.xml`, `ui/CitiesActivity.kt`, `res/layout/activity_cities.xml`: abas independentes (`Fim de Semana` | `Próximos 6 Dias` e `Lista FDS` | `Lista 6 Dias`) com **Cidades**, **Atualizar** e **Fixar** contextualizados.
- `app/build.gradle.kts`: `versionCode = 8`, `versionName = "0.5.0"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Aviso menor de compilador em `WeatherParser.kt:271` (interop Java nullable em `date.dayOfWeek`).
- Teste em aparelho físico Motorola Edge 30 (`v0.5.0`): **NOT RUN**.

## Próximo passo
Instalar a `v0.5.0` por cima da `v0.4.1`, testar a aba **`Próximos 6 Dias`**, editar a **`Lista 6 Dias`** separadamente da **`Lista FDS`** e fixar o segundo widget na tela inicial.
