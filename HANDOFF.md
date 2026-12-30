# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `b12693d` (`v0.5.1`)
- **Objetivo autorizado:** Adicionar botão dedicado de atualização (`↻`) no canto inferior direito dos dois widgets com feedback visual imediato no próprio widget e horário da última atualização (`HH:mm`), além de ajuste fino de altura para exibir **16 cidades inteiras (FDS)** e **7 cidades inteiras (6 Dias)** sem cortar a última linha (`v0.5.2`).

## Mudanças realizadas (`v0.5.2`)
- `res/drawable/bg_refresh_btn.xml`: estilo discreto de botão arredondado para `↻`.
- `res/layout/widget_weather_grid.xml`: botão `btn_widget_refresh` (`↻`) posicionado no canto inferior direito da barra da legenda.
- `widget/WeatherWidgetProvider.kt` e `widget/SixDayWidgetProvider.kt`: feedback visual instantâneo (`…` + `"Atualizando previsão..."`) ao tocar no botão/legenda e exibição do horário `HH:mm` da última atualização ao concluir.
- `res/layout/widget_list_row.xml`: ajuste fino (`row` `1.5dp`, `card` `6.5dp`, gap `5.5dp`) para caber 16 cidades (8 linhas) inteiras.
- `res/layout/widget_six_day_card.xml`: ajuste fino (`margin` `2dp`, `padding` `5.5dp`, gap `4.5dp`) para caber 7 cidades inteiras.
- `app/build.gradle.kts`: `versionCode = 10`, `versionName = "0.5.2"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 50s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.5.2`): **NOT RUN**.

## Próximo passo
Instalar a `v0.5.2` por cima da `v0.5.1` e validar o botão `↻`, o feedback visual `"Atualizando previsão..."` e o encaixe de 16 cidades (FDS) e 7 cidades (6 Dias).
