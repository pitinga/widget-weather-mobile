# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `344a95f` (`v0.2.0`)
- **Objetivo autorizado:** Melhorar espaçamento horizontal/vertical dos cards e aumentar fonte dos nomes das cidades no Motorola Edge 30, adicionar feedback visual ao tocar no widget para atualizar, e eliminar todos os avisos de build/CI migrando para versões LTS/Node 24 (`v0.2.1`).

## Mudanças realizadas (`v0.2.1`)
- `res/layout/widget_city_card.xml` e `widget_weather_grid.xml`: padding interno horizontal `8dp`, margem horizontal entre cards `2.5dp`, padding externo horizontal `5dp`, **nomes das cidades ampliados para `10.8sp`**, equilíbrio vertical ajustado (`marginTop="6dp"`, `paddingTop/Bottom="5dp"`, divisória `44dp`).
- `widget/WeatherWidgetProvider.kt`: adicionado `Toast` curto (`"Atualizando previsão..."`) ao tocar no widget para forçar atualização.
- `build.gradle.kts`: **AGP `8.5.2 → 8.6.1`** (suporte nativo a `compileSdk = 35`, zero warnings no Gradle).
- `app/build.gradle.kts`: `versionCode = 4`, `versionName = "0.2.1"`.
- `.github/workflows/android-apk.yml`: **JDK 21 (Temurin LTS)**, `actions/checkout@v6`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `actions/upload-artifact@v7` (`archive: false` para download direto do `.apk` sem `.zip`).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 38s, **0 warnings**.
- JUnit: **14 testes (`CptecParserTest`: 3, `WeatherParserTest`: 11), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.2.1`): **NOT RUN**.
- Warnings no GitHub Actions (`v0.2.1`): pendente de confirmação após conclusão do run.

## Próximo passo
Validar o run do GitHub Actions (confirmar 0 warnings + download direto `.apk`) e testar a `v0.2.1` no Motorola Edge 30.
