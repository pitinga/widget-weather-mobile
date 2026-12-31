# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `78ed3d5` (`v0.9.2`)
- **Objetivo autorizado:** Remover o emoji `💧` para aumentar os textos M/T nos dois widgets (e prévias no app), deixar claro `"Chuva M: Manhã | T: Tarde"` na legenda e corrigir o cabeçalho da tela de cidades (`v0.9.3`).

## Mudanças realizadas (`v0.9.3`)
- `app/build.gradle.kts`: `versionCode = 26`, `versionName = "0.9.3"`.
- `res/values/colors.xml`: adicionado token `@color/rain_text` (`#FFBAE6FD`).
- `res/drawable/ic_arrow_back.xml`: ícone vetorial M3 branco (`24×24dp`, `autoMirrored="true"`).
- `model/City.kt`, `SixDayWidgetService.kt`, `WeatherWidgetService.kt`: removidos emojis `💧` de `rainPeriodSingleLine` (`"M: XX% | T: YY%"`), `rainPeriodCompact` (`"M:XX% | T:YY%"`), `rainPeriodStacked` e placeholders.
- `WeatherWidgetProvider.kt`, `SixDayWidgetProvider.kt`, `res/layout/widget_weather_grid.xml`: legenda atualizada para `"Chuva M: Manhã | T: Tarde"`.
- `ui/MainActivity.kt`: removido `💧` do texto de ajuda.
- `res/layout/widget_six_day_card.xml`: `paddingLeft`/`Right` `3dp` (header `5dp` para manter alinhamento em `8dp`) e `d0_rain`..`d5_rain` com `8.5sp`, `sans-serif-condensed`, `includeFontPadding="false"`, `@color/rain_text`.
- `res/layout/widget_list_row.xml` e `widget_city_card.xml`: textos M/T com `8.8sp`, `includeFontPadding="false"`, `@color/rain_text`.
- `res/layout/activity_main.xml`: placeholders `"v0.8.0"` → `"v0.9.3"`, `ScrollView` com `clipToPadding="false"` e `paddingBottom="4dp"`.
- `res/layout/activity_cities.xml` e `ui/CitiesActivity.kt`: `btn_back_cities` convertido para `<ImageButton>` (`48×48dp`, `bg_refresh_btn`, `ic_arrow_back`, `findViewById<View>`), título `16.5sp` (`maxLines="1"`, `ellipsize="end"`) e subtítulo `"Lista deste widget • arraste ☰"` (`12sp`, `maxLines="2"`).
- `test/.../WeatherParserTest.kt`: asserções atualizadas sem `💧`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `rg -n '💧' app/src/`: **nenhuma ocorrência encontrada**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 56s** (41 actionable tasks: 21 executed, 20 up-to-date).
- JUnit: **21 testes (`CptecParserTest`: 5, `WeatherParserTest`: 16), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.9.3`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.9.3.apk` e confirmar no Motorola Edge 30:
1. 7 cidades sem rolagem e textos `M:XX% | T:YY%` legíveis sem quebra no widget **Próximos 6 Dias**.
2. 16 cidades (8 linhas) sem corte na borda inferior e textos `M: XX% | T: YY%` maiores no **Fim de Semana**.
3. Legenda `"Chuva M: Manhã | T: Tarde"` no rodapé dos dois widgets.
4. Botão voltar `←` visível e subtítulo em 1 linha na tela **Cidades**.
