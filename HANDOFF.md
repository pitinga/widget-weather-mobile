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
- CI GitHub Actions: Run **#53055463991** (`83e8a8c`) — **success**.
- APK assinado (`rota-clima-rs-v1.0.0.apk`, `4,023,899` bytes): validado via `apksigner` (`CN=RotaClimaRS, OU=Mobile, O=pitinga, L=PortoAlegre, ST=RS, C=BR`) e `aapt2` (`versionCode='33'`, `versionName='1.0.0'`).
- Tag anotada `v1.0.0` enviada (`83e8a8c`) e GitHub Release publicada: `https://github.com/pitinga/widget-weather-mobile/releases/tag/v1.0.0`.
- Limitação conhecida: upload direto de asset binário para `uploads.github.com` a partir desta VM retornou `HTTP 401: Bad credentials` no proxy do plugin; seguindo o mesmo padrão da `v0.8.2`, a Release linka diretamente para o APK assinado no Run #53055463991.
- Teste visual em aparelho físico Motorola Edge 30 (`v1.0.0`): **NOT RUN**.

## Próximo passo
1. Instalar o APK da Release `v1.0.0` (`Run #53055463991`) no Motorola Edge 30 para validação visual final (`São Francisco de Paula` inteiro e ambos os widgets com `Manhã:`/`Tarde:` empilhados).
2. *(Opcional)* Adicionar job de upload automático do `.apk` nos Assets da Release ao disparar tags `v*` em `.github/workflows/android-apk.yml`.
