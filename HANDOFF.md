# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `5c5515e` (`v0.7.1`)
- **Objetivo autorizado:** Substituir a grade branca vazia do seletor de widgets por prévias realistas (`android:previewLayout`), corrigir o ícone com borda branca usando ícone adaptativo (`mipmap-anydpi-v26`) e atualizar a descrição antiga `"Grade 2x7"` (`v0.7.2`).

## Mudanças realizadas (`v0.7.2`)
- `app/build.gradle.kts`: `versionCode = 16`, `versionName = "0.7.2"`.
- `res/layout/preview_widget_weekend.xml` e `res/layout/preview_widget_six_day.xml`: prévias estáticas `RemoteViews` em tema AMOLED com cards verde/amarelo/vermelho, legenda e botão `↻`.
- `res/xml/weather_widget_info.xml` e `res/xml/six_day_widget_info.xml`: adicionado `android:previewLayout`.
- `res/drawable/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, `res/mipmap-anydpi-v26/ic_launcher_round.xml` e `AndroidManifest.xml`: ícone adaptativo sem borda branca.
- `res/values/strings.xml`: descrições atualizadas (`até 16 visíveis sem rolar` / `até 7 visíveis sem rolar`).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 45s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual no seletor de widgets do Motorola Edge 30 (`v0.7.2`): **NOT RUN**.

## Próximo passo
Instalar a `v0.7.2` por cima da `v0.7.1` e verificar as prévias dos dois widgets e o ícone adaptativo no seletor de widgets do Android.
