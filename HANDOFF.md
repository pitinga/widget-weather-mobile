# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência anterior:** `69a5594` (docs `v1.0.0`) / tag `v1.0.0` (`83e8a8c`)
- **Objetivo autorizado:** Criar o workflow de `.aab` assinado e deixar o **Rota Clima RS** pronto para publicação na Google Play Store (`v1.0.1`, `versionCode = 34`).

## Mudanças realizadas (`v1.0.1`)
- `app/build.gradle.kts`: `compileSdk = 36`, `targetSdk = 36`, `versionCode = 34`, `versionName = "1.0.1"`, `signingConfig` `release` (`RELEASE_KEYSTORE_*` com fallback `KEYSTORE_*`), R8 (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`).
- `app/proguard-rules.pro`: regras R8 para stack traces (`SourceFile,LineNumberTable`), `WeatherWorker` e `widget.**`.
- `app/src/main/AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`: HTTPS obrigatório (`usesCleartextTraffic="false"`) e regras de backup Android 12–16.
- `.github/workflows/android-play-aab.yml`: gera, assina, verifica (`jarsigner -verify -strict`) e envia artifacts `rota-clima-rs-v<versão>-vc<versionCode>.aab` e `-mapping.txt`, com upload opcional para o Google Play via `workflow_dispatch` (`r0adkll/upload-google-play@e738b9dd8f2476ea806d921b64aacd24f34515a5`).
- `PRIVACY_POLICY.md`, `distribution/whatsnew/whatsnew-pt-BR`, `docs/play-store/ic_launcher_512.png`, `docs/play-store/feature-graphic-1024x500.png`, `docs/guides/play-store-publishing.md`: kit completo da Play Store.
- `res/layout/activity_main.xml`, `forecast/sources/SourceHttpClient.kt`, `README.md`, `ROADMAP.md`, `CHANGELOG.md`, `docs/guides/README.md`, `docs/guides/ai-screenshot-review-guide.md`: atualizados para `v1.0.1` e API 36.
- `docs/plans/infrastructure-play-store-release-1.0.1.md` (indexado em `docs/plans/README.md`): plano de retomada com opções de arquitetura privada vs pública, chaves, rebranding nacional e novo ícone.

## Testes e evidências
- Verificação de privacidade e fronteira (`! rg` para termos privados e imports de parser/fonte/`widgetweather.forecast.*` em `widget/` e `ui/`): **PRIVACY_AND_BOUNDARY_CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 1m 08s** (41 actionable tasks: 23 executed, 18 up-to-date) — **30 testes JUnit (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- `./gradlew bundleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease --no-daemon`: **BUILD SUCCESSFUL in 47s** (39 actionable tasks: 6 executed, 33 up-to-date) — gerou `app-release.aab` (`1.6M`) e `mapping.txt` (`7.9M`). *(Nota: `lintVitalAnalyzeRelease` sofreu `HTTP 429` temporário do Maven Central nesta VM ao baixar `org.apache.groovy:groovy:4.0.29`.)*
- Execução real do workflow no GitHub Actions (`[skip ci]` solicitado pelo usuário): **NOT RUN**.
- Teste visual em aparelho físico Motorola Edge 30 do build R8 `release` (`v1.0.1`): **NOT RUN**.

## Próximo passo
Retomar pelo plano em [`docs/plans/infrastructure-play-store-release-1.0.1.md`](docs/plans/infrastructure-play-store-release-1.0.1.md):
1. Definir arquitetura de build/assinatura (`ALT-001` repo privado dedicado, `ALT-002` pipeline privado central existente ou `ALT-003` manter neste repo).
2. Definir novo nome nacional, `applicationId` (`br.com.pitinga.widgetweather` vs `com.pitinga.<slug>`) e cidades padrão.
3. Gerar e aprovar novo ícone adaptativo AMOLED + banner `1024×500`, validar `lintVitalRelease` e `.aab` assinado no CI, e realizar o 1º upload manual no Google Play Console.
