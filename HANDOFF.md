# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `b69d92c` (`v0.8.3`)
- **Objetivo autorizado:** Exibir chance de chuva separada por período (**Manhã** `06h–12h` e **Tarde** `12h–18h`) no formato `💧 M: XX% | T: YY%` (e empilhado em 2 linhas no widget de 6 dias), adicionar legenda `💧 M: Manhã | T: Tarde` no rodapé e sincronizar o ícone do tempo ao maior risco diurno (`06h–18h`) (`v0.9.0`).

## Mudanças realizadas (`v0.9.0`)
- `app/build.gradle.kts`: `versionCode = 23`, `versionName = "0.9.0"`.
- `model/City.kt`: adicionados `morningRainProbability`, `afternoonRainProbability`, `rainPeriodSingleLine` (`💧 M: XX% | T: YY%`) e `rainPeriodStacked` (`💧 M: XX%\nT: YY%`) em `DayForecast`.
- `data/WeatherParser.kt`: incluído `hourly=precipitation_probability` em `buildOpenMeteoUrl`; adicionado `extractMorningAfternoonRain` (média dos picos multi-modelo em `06..11` e `12..17`); `reconcileEmojiWithRain` passa a usar `max(Manhã, Tarde)` quando há dados horários (ignorando chuva de madrugada `00h–05h`).
- `res/layout/widget_list_row.xml` e `widget_city_card.xml`: `tv_sat_rain` e `tv_sun_rain` em linha própria largura total abaixo de `[ícone + temp]`, preservando o encaixe de 16 cidades sem rolagem.
- `res/layout/widget_six_day_card.xml`: `d0_rain..d5_rain` em 2 linhas empilhadas (`💧 M: XX%\nT: YY%`) com espaçamento ajustado para manter as 7 cidades sem rolagem.
- `res/layout/widget_weather_grid.xml`, `WeatherWidgetProvider.kt`, `SixDayWidgetProvider.kt`, `WeatherWidgetService.kt`, `SixDayWidgetService.kt`, `MainActivity.kt`: vinculação dos novos formatos e legenda `💧 M: Manhã | T: Tarde` no rodapé e na ajuda.
- `test/.../WeatherParserTest.kt`: novo teste unitário validando extração horária Manhã/Tarde, exclusão de chuva de madrugada e formatação.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 10s.
- JUnit: **20 testes (`CptecParserTest`: 5, `WeatherParserTest`: 15), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.9.0`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.9.0.apk`, tocar em `↻` para baixar os dados horários e validar visualmente o formato `💧 M: XX% | T: YY%`, a legenda no rodapé e o encaixe de 16 cidades (Fim de Semana) e 7 cidades (6 Dias).
