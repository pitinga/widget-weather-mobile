# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `a8c2b47` (`feat: scaffold native Android weather widget v0.1.0 and sync .agents skills`)
- **Objetivo autorizado:** Ajustar o espaçamento vertical entre os cards na tela cheia do Motorola Edge 30, ampliar legibilidade e exibir discretamente as datas da previsão (`Sáb dd/MM • Dom dd/MM`) na barra da legenda inferior (`v0.1.1`).

## Mudanças realizadas (`v0.1.1`)
- `app/build.gradle.kts`: `versionCode` `1 → 2`, `versionName` `0.1.0 → 0.1.1`.
- `res/layout/widget_city_card.xml`: `layout_height="match_parent"` e `gravity="center_vertical"` para eliminar espaços vazios entre as linhas, margens reduzidas (`1.5dp`), fontes e ícones ampliados e ajuste do cabeçalho (`9.5sp`) para evitar truncar `9. São Francisco de Paula`.
- `res/layout/widget_weather_grid.xml`: adicionada linha discreta `tv_legend_dates` dentro da legenda inferior.
- `model/City.kt`, `data/WeatherParser.kt`, `data/WeatherRepository.kt`, `widget/WeatherWidgetProvider.kt`: extração e exibição dinâmica de `Sáb dd/MM • Dom dd/MM  •  Open-Meteo`.
- `app/src/test/.../WeatherParserTest.kt`: adicionado teste `extractWeekendDatesLabel`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 08s.
- `WeatherParserTest`: **9 testes, 0 falhas, 0 erros, 0 ignorados** (`0.151s`).
- Visual no aparelho físico após `v0.1.1`: **NOT RUN** (aguardando instalação do novo APK no Motorola Edge 30).

## Próximo passo
Validar visualmente a `v0.1.1` no Motorola Edge 30. Para a `v0.2.0`, decidir se ativamos o compilado **multi-modelo** (ECMWF + GFS + ICON via Open-Meteo) e/ou integração complementar com **CPTEC/INPE**.
