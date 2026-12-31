# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `1bbed0e` (Gradle `9.9.4` + AGP `9.5.3`, 0 avisos no CI)
- **Objetivo autorizado:** Gerar APK nomeado com app + versão (`rota-clima-rs-v0.8.0.apk`), exibir versão instalada no gerenciador, tornar configurável e visível o intervalo de atualização automática e compactar o menu de widgets para `4 × 2` com títulos limpos (`v0.8.0`).

## Mudanças realizadas (`v0.8.0`)
- `app/build.gradle.kts`: `versionCode = 19`, `versionName = "0.8.0"`.
- `.github/workflows/android-apk.yml`: empacota e envia o artefato diretamente como `rota-clima-rs-v<versionName>.apk`.
- `data/WeatherWorker.kt`: persistência de intervalo (`15 min`, `30 min`, `1 hora`, `2 horas`, `6 horas`, `Somente manual`) e política `UPDATE` / `cancelUniqueWork`.
- `ui/MainActivity.kt` e `res/layout/activity_main.xml`: badge `v0.8.0` no topo + rodapé com versão e seletor **`Auto: 1 hora ▾`**.
- `res/values/strings.xml`, `res/xml/*_widget_info.xml`, `res/layout/preview_widget_*.xml`: títulos curtos (`Fim de Semana` / `Próximos 6 Dias`), descrições em 1 linha, `4 × 2` compacto (2 linhas de cards fiéis ao widget real) e `updatePeriodMillis="0"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 15s.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.8.0`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.8.0.apk` por cima da `v0.7.4` e validar versão visível, seletor de intervalo de atualização e menu de widgets `4 × 2`.
