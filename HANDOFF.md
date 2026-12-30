# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `469f9bb` (`v0.1.1`)
- **Objetivo autorizado:** Implementar previsão multi-fonte ponderada (**CPTEC/INPE principal 60% + Open-Meteo ECMWF/GFS/ICON auxiliar 40%**), melhorar aproveitamento de espaço/tipografia no Motorola Edge 30 e preparar assinatura persistente no CI para permitir atualização sem desinstalar (`v0.2.0`).

## Mudanças realizadas (`v0.2.0`)
- `model/City.kt`: adicionados os 14 IDs oficiais do CPTEC/INPE verificados ao vivo, `CptecDayForecast`, `weatherEmoji` e `sourcesLabel`.
- `data/CptecParser.kt`: parser XML puro para `servicos.cptec.inpe.br/XML/cidade/7dias/{id}/previsao.xml` + mapeamento de siglas `<tempo>` para emojis.
- `data/WeatherParser.kt`: Open-Meteo multi-modelo (`ecmwf_ifs025`, `gfs_seamless`, `icon_seamless`) + ponderação `0.60 * CPTEC + 0.40 * Open-Meteo` com fallback automático.
- `data/WeatherRepository.kt`: fetch paralelo do CPTEC (pool de 5 threads, timeout 6s) + Open-Meteo em lote + cache offline completo.
- `widget/WeatherWidgetProvider.kt` e `ui/MainActivity.kt`: ícones prioritários do CPTEC e exibição dinâmica das fontes ativas na legenda/status.
- `res/layout/widget_city_card.xml` e `widget_weather_grid.xml`: margens reduzidas (`3dp` root, `1dp` card), ícones (`21sp`), temperaturas (`12sp` branco puro), divisória (`48dp`).
- `app/build.gradle.kts` (`versionCode = 3`, `versionName = "0.2.0"`) e `.github/workflows/android-apk.yml`: suporte a keystore persistente via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
- Testes: `CptecParserTest` (3) e `WeatherParserTest` (11).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 51s.
- JUnit: **14 testes (`CptecParserTest`: 3, `WeatherParserTest`: 11), 0 falhas, 0 erros, 0 ignorados**.
- IDs CPTEC e chaves JSON multi-modelo do Open-Meteo verificados ao vivo em `2026-12-30`.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.2.0`): **NOT RUN**.

## Próximo passo
Configurar os secrets de keystore no GitHub (para atualizações por cima sem desinstalar), instalar a `v0.2.0` no Edge 30 e validar a renderização e o consenso `CPTEC 60% + ECMWF/GFS/ICON 40%`.
