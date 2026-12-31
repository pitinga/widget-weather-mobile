# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `3cd1631` (`v0.9.1`)
- **Objetivo autorizado:** Corrigir contradição inversa (ícone `🌧️` em dias com baixa chuva diurna como POA `4%/25%` e Gravataí `5%/27%`), melhorar legibilidade dos percentuais M/T nos dois widgets e ampliar o botão `↻` no rodapé (`v0.9.2`).

## Mudanças realizadas (`v0.9.2`)
- `app/build.gradle.kts`: `versionCode = 25`, `versionName = "0.9.2"`.
- `data/WeatherParser.kt`: `reconcileEmojiWithRain` agora é bidirecional pelo pico diurno (`max(M, T)`): `< 30%` rebaixa ícones de chuva para `🌤️`; `30%–59%` suaviza `🌧️`/`⛈️` para `🌦️`; `60%–74%` usa `🌦️`; `≥ 75%` usa `🌧️`/`⛈️`.
- `data/CptecParser.kt`: siglas noturnas (`cn`, `pcn`, `pnn`) mapeadas para `🌤️` em vez de `🌧️`/`🌦️`.
- `model/City.kt`, `SixDayWidgetService.kt`, `MainActivity.kt`, `res/layout/widget_six_day_card.xml`: formato compacto `💧M:XX%|T:YY%` com fonte ampliada de `5.6sp` para `6.4sp` em linha única.
- `res/layout/widget_list_row.xml` e `widget_city_card.xml`: fonte de `💧 M: XX% | T: YY%` ampliada de `7.2sp` para `7.8sp`.
- `res/layout/widget_weather_grid.xml`: botão `↻` ampliado de `28dp` para `32dp`.
- `test/.../WeatherParserTest.kt`: novo teste unitário cobrindo todas as faixas da reconciliação bidirecional e `rainPeriodCompact`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 51s.
- JUnit: **21 testes (`CptecParserTest`: 5, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.9.2`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.9.2.apk` e confirmar que dias secos/baixa chuva diurna (POA, Butiá, Gravataí no Dom 03) exibem `🌤️` e que os textos M/T nos dois widgets ficaram mais legíveis sem quebra.
