# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `729856b` (após `v0.7.4` `e7fe281`)
- **Objetivo autorizado:** Eliminar o aviso `Out-of-date Gradle version` no GitHub Actions migrando para **Gradle `9.9.4` (Wrapper)** + **AGP `9.5.3`** (Kotlin integrado).

## Mudanças realizadas
- `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar`: Gradle Wrapper `9.9.4`.
- `build.gradle.kts` e `app/build.gradle.kts`: AGP `8.6.1 → 9.5.3` com Kotlin integrado (removidos `org.jetbrains.kotlin.android` e `kotlinOptions`).
- `.github/workflows/android-apk.yml`: `gradle/actions/setup-gradle@v6` usando `./gradlew` automaticamente.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon` (Gradle `9.9.4` + AGP `9.5.3` + Build-Tools `36.0.0`): **BUILD SUCCESSFUL** em 2m 27s.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Prévias `4 × 3` e ícone adaptativo (`v0.7.4`): **validadas visualmente** nos prints enviados pelo usuário no Motorola Edge 30.

## Próximo passo
Confirmar **0 annotations/avisos** no workflow do GitHub Actions com Gradle `9.9.4`.
