# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `7ec761b` (`v0.9.0`)
- **Objetivo autorizado:** Centralizar conteúdo dentro das células de Sábado/Domingo no widget Fim de Semana e exibir `💧 M: XX% | T: YY%` em linha única (sem quebra de linha) no widget Próximos 6 Dias (`v0.9.1`).

## Mudanças realizadas (`v0.9.1`)
- `app/build.gradle.kts`: `versionCode = 24`, `versionName = "0.9.1"`.
- `res/layout/widget_list_row.xml` e `widget_city_card.xml`: centralizados os blocos de Sábado/Domingo (`gravity="center_horizontal"`), linha `[ícone + temp]` (`wrap_content`) e texto `💧 M: XX% | T: YY%` (`gravity="center"`).
- `res/layout/widget_six_day_card.xml`, `SixDayWidgetService.kt` e `MainActivity.kt`: unificado `d0_rain..d5_rain` para `rainPeriodSingleLine` (`💧 M: XX% | T: YY%`) em `maxLines="1"`, fonte `5.6sp`, padding horizontal `5dp`, mantendo o encaixe das 7 cidades sem rolagem.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 49s.
- JUnit: **20 testes (`CptecParserTest`: 5, `WeatherParserTest`: 15), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.9.1`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.9.1.apk` e confirmar o alinhamento centralizado no widget Fim de Semana e a linha única `💧 M: XX% | T: YY%` sem quebra nem corte no widget de 6 dias.
