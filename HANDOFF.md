# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `460e6fb` (skill `android-ux-material3` adicionada após `v0.6.2` `25177a2`)
- **Objetivo autorizado:** Aplicar todas as correções levantadas na revisão de interface com `android-ux-material3` (Edge-to-Edge, `WindowInsets`, alvos `48dp`, acessibilidade WCAG 2.2 AA, tokens em `colors.xml`, botão voltar, estados de loading/offline) sem alterar o encaixe vertical dos widgets (`v0.7.0`).

## Mudanças realizadas (`v0.7.0`)
- `app/build.gradle.kts`: `versionCode = 14`, `versionName = "0.7.0"`.
- `res/values/colors.xml` e `res/values/styles.xml`: tokens semânticos dark M3 e remoção de `statusBarColor`/`navigationBarColor` obsoletos no API 35.
- `ui/MainActivity.kt` e `res/layout/activity_main.xml`: Edge-to-Edge (`WindowCompat` + `WindowInsetsCompat`), margens `16dp`, alvos `minHeight="48dp"`, `contentDescription="Ajuda"`, `LiveRegion`, `ProgressBar` linear `pb_loading`, barra offline/erro `retry_bar` com `Tentar novamente`.
- `ui/CitiesActivity.kt`, `res/layout/activity_cities.xml`, `res/layout/item_city_manage.xml`, `res/layout/item_city_search_result.xml`: Edge-to-Edge + `ime` insets, botão `←` (`48×48dp`), `drag_handle` e `btn_remove_city` `48×48dp`, contraste `#94A3B8`, `pb_search_loading`, `LiveRegion`, copy aprimorado de busca vazia.
- `res/layout/widget_weather_grid.xml`: adicionado `contentDescription="Atualizar previsão"` em `btn_widget_refresh` (sem mudar dimensões).
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 45s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.7.0`): **NOT RUN**.

## Próximo passo
Instalar a `v0.7.0` por cima da `v0.6.2` e validar Edge-to-Edge, teclado na busca de cidades, alvos `48dp`, barra offline/loading e acessibilidade.
