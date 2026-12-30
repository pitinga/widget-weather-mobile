# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `35acea6` (`v0.3.0`)
- **Objetivo autorizado:** Corrigir todos os problemas identificados nos testes reais da `v0.3.0` no Motorola Edge 30 (`v0.4.0`): corte vertical com >14 cidades, card ímpar esticado, `(Origem)` em Porto Alegre, lista de busca persistente e teclado na tela `Cidades`, botão `OK` espremido e status truncado na `MainActivity`.

## Mudanças realizadas (`v0.4.0`)
- **Widget rolável nativo (`ListView` + `RemoteViewsService`):** criado `widget/WeatherWidgetService.kt` + `res/layout/widget_list_row.xml`, atualizado `widget/WeatherWidgetProvider.kt`, `res/layout/widget_weather_grid.xml` e `AndroidManifest.xml` (`BIND_REMOTEVIEWS`).
- **Card ímpar alinhado:** placeholder invisível na coluna direita tanto no `WeatherWidgetService` quanto na `MainActivity`.
- **Default limpo:** `Porto Alegre (Origem)` → `Porto Alegre` em `model/City.kt`.
- **Tela `Cidades` (`CitiesActivity.kt` + `activity_cities.xml` + `item_city_search_result.xml`):**
  - Fecha a lista de resultados e o teclado automaticamente ao adicionar uma cidade.
  - Botão **Limpar** visível durante buscas + ação de busca no teclado (`IME_ACTION_SEARCH`) + ocultar teclado ao buscar.
  - Cidades já adicionadas já aparecem como **`✓` desabilitado** (botão alargado para `52dp`).
- **Status do app (`activity_main.xml`):** `tv_status` em até 2 linhas para não cortar `40%`.
- `app/build.gradle.kts`: `versionCode = 6`, `versionName = "0.4.0"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 49s, **0 warnings**.
- JUnit: **16 testes (`CptecParserTest`: 5, `WeatherParserTest`: 11), 0 falhas, 0 erros, 0 ignorados**.
- Teste em aparelho físico Motorola Edge 30 (`v0.4.0` + primeiro update por cima da `v0.3.0`): **NOT RUN**.

## Próximo passo
Baixar o APK `v0.4.0`, instalar **direto por cima da `v0.3.0`** (validando a chave persistente), testar a rolagem com 17–21 cidades e o fluxo da tela `Cidades`.
