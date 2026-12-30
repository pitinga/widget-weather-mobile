# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `d793572` (`v0.4.0`)
- **Objetivo autorizado:** Implementar o **modo domingo (hoje)** (`v0.4.1`): quando o dia atual no fuso `America/Sao_Paulo` for domingo, exibir apenas a previsão de domingo (`Domingo (Hoje):`) sem pular para o próximo fim de semana.

## Mudanças realizadas (`v0.4.1`)
- `model/City.kt`: adicionado `isSundayOnly: Boolean = false` em `CityForecast`.
- `data/WeatherParser.kt`: adicionados `resolveTodaySundayIndex`, `formatSingleDayBadge`, tratamento `isSundayOnly` em `parseBatchResponse` e formato `"Dom dd/MM (Hoje)"` em `extractWeekendDatesLabel`.
- `data/WeatherRepository.kt`: passa `LocalDate.now(ZoneId.of("America/Sao_Paulo"))` tanto no `loadCached` quanto no `fetchAndCache`.
- `res/layout/widget_list_row.xml` e `res/layout/widget_city_card.xml`: adicionados IDs para o bloco de sábado, divisória e rótulo de domingo.
- `widget/WeatherWidgetService.kt` e `ui/MainActivity.kt`: escondem coluna de sábado e divisória e exibem `"Domingo (Hoje):"` quando `isSundayOnly == true`.
- `app/src/test/.../WeatherParserTest.kt`: novo teste cobrindo modo domingo.
- `app/build.gradle.kts`: `versionCode = 7`, `versionName = "0.4.1"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 08s, **0 warnings**.
- JUnit: **17 testes (`CptecParserTest`: 5, `WeatherParserTest`: 12), 0 falhas, 0 erros, 0 ignorados**.
- Teste em aparelho físico Motorola Edge 30 no domingo real: **NOT RUN**.

## Próximo passo
Baixar o APK `v0.4.1` e instalar direto por cima da `v0.4.0` (mesma chave persistente).
