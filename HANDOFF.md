# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `7e3b50e` (`v0.11.3`)
- **Objetivo autorizado:** Fechar a versão **`v1.0.0`** (`versionCode = 33`), atualizar o `README.md` com capturas reais do dispositivo, criar a tag anotada `v1.0.0` e publicar a GitHub Release com o APK assinado pelo CI (`rota-clima-rs-v1.0.0.apk`).

## Mudanças realizadas (`v1.0.0`)
- `app/build.gradle.kts`: `versionCode = 33`, `versionName = "1.0.0"`.
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `docs/guides/ai-screenshot-review-guide.md`: atualizados para `v1.0.0`.
- `docs/images/widget-fim-de-semana.png`, `docs/images/widget-proximos-6-dias.png`, `docs/images/gerenciador-cidades.png`: capturas reais do Motorola Edge 30 adicionadas ao repositório.
- `README.md`: galeria com as 3 capturas reais, funcionalidades da `v1.0.0`, arquitetura `forecast/`, contagem atual de 30 testes unitários e instruções de download pela Release.
- `ROADMAP.md`, `CHANGELOG.md`, `HANDOFF.md`: consolidados para `v1.0.0`.

## Testes e evidências
- Verificação de fronteira (`! rg "CptecParser|WeatherParser|widgetweather\.forecast\.|CPTEC" .../widget` e `! rg "CptecParser|WeatherParser|widgetweather\.forecast\." .../ui`): **CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 58s** (41 actionable tasks: 19 executed, 22 up-to-date).
- JUnit: **30 testes (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v1.0.0`): **NOT RUN**.

## Próximo passo
1. Aguardar conclusão do CI na `main` para `v1.0.0`, baixar o APK assinado `rota-clima-rs-v1.0.0.apk`, criar/enviar a tag `v1.0.0` e publicar a GitHub Release `v1.0.0`.
2. Instalar o APK da Release `v1.0.0` no Motorola Edge 30 para validação visual final (`São Francisco de Paula` inteiro e ambos os widgets com `Manhã:`/`Tarde:` empilhados).
