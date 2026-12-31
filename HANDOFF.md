# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `81bbe0d` (`v0.9.3`)
- **Objetivo autorizado:** Separar completamente a camada de busca/merge/resolução de conflitos de previsão da camada de apresentação (`ui/` e `widget/`), permitir adicionar/remover fontes sem alterar a interface, corrigir a contradição de ícones na faixa `30%–59%` e dar respiro lateral ao texto M/T dos 6 Dias (`v0.10.0`).

## Mudanças realizadas (`v0.10.0`)
- `app/build.gradle.kts`: `versionCode = 27`, `versionName = "0.10.0"`.
- **Nova camada `forecast/`:**
  - `forecast/ForecastSource.kt`: `WeatherCondition`, `SourceDayForecast`, `ForecastSource`, `WeightedSourceDay`.
  - `forecast/ForecastMerger.kt`: merge ponderado, resolução determinística de ícones (`<45%` seco, `45–74%` `🌦️`, `≥75%` `🌧️`/`⛈️`), `AlertLevel` e badges.
  - `forecast/sources/SourceHttpClient.kt`, `OpenMeteoSource.kt`, `CptecSource.kt`: fontes plugáveis isoladas.
  - `forecast/ForecastAggregator.kt`: orquestra N fontes com tolerância a falhas parciais e gera snapshots prontos para exibição.
  - `forecast/SnapshotCacheCodec.kt`: serialização JSON do snapshot resolvido (desacoplado das APIs externas).
- `data/WeatherRepository.kt`: camada fina que delega ao `ForecastAggregator` e persiste snapshots resolvidos (com fallback legado único).
- `data/WeatherParser.kt`: `reconcileEmojiWithRain` delega para `ForecastMerger.resolveCondition`.
- `ui/MainActivity.kt`, `widget/WeatherWidgetService.kt`, `widget/SixDayWidgetService.kt`: zero imports/chamadas a parsers ou fontes.
- `res/layout/widget_six_day_card.xml`: `d0_rain`..`d5_rain` ajustados de `8.5sp` para `8.0sp` (`sans-serif-condensed`).
- `res/layout/activity_main.xml`: placeholders `"v0.9.3"` → `"v0.10.0"`.
- `test/.../ForecastMergerTest.kt` e `WeatherParserTest.kt`: novos testes de camada de domínio/merge e expectativas atualizadas para o corte determinístico de `45%`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- Verificação de fronteira (`rg` em `ui/` e `widget/` por parsers/fontes/merger/aggregator): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 1m 6s** (41 actionable tasks: 21 executed, 20 up-to-date).
- JUnit: **24 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 3, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.10.0`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.10.0.apk` e confirmar no Motorola Edge 30:
1. Cidades com o mesmo pico diurno de chuva (ex.: `Nova Petrópolis Dom 03` e `São Francisco de Paula Dom 03` em `53%`) exibem o **mesmo ícone** (`🌦️`).
2. `M:XX% | T:YY%` nos 6 Dias (`8.0sp` condensed) com respiro lateral entre os divisores e 7 cidades sem rolagem.
3. 16 cidades no Fim de Semana sem corte na borda inferior e `v0.10.0` no cabeçalho/rodapé do app.
