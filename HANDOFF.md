# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `07e1d3f` (`v0.6.0`)
- **Objetivo autorizado:** Corrigir o corte na borda inferior da 8ª linha do widget de Fim de Semana e evoluir a tela `Editar Cidades` com **reordenação arrastando (`RecyclerView` + `ItemTouchHelper`)**, visual limpo, **divisor de dobra do widget** e **barra de `Desfazer` (Undo)** (`v0.6.1`).

## Mudanças realizadas (`v0.6.1`)
- `app/build.gradle.kts`: adicionada dependência `androidx.recyclerview:recyclerview:1.3.2`; `versionCode = 12`, `versionName = "0.6.1"`.
- `res/layout/widget_list_row.xml` e `widget_weather_grid.xml`: `row` `1.5dp`, `card` `6.5dp`, `marginTop` `5.5dp`, vão acima da legenda reduzido (`4dp → 2dp`) e `paddingBottom` do root `3dp`.
- `ui/CitiesAdapter.kt`, `ui/CitiesActivity.kt`, `res/layout/activity_cities.xml`, `res/layout/item_city_manage.xml`:
  - Drag-and-drop fluido pelo ícone `☰` (renumera e salva automaticamente ao soltar).
  - Visual limpo sem repetição de botões `↑`/`↓`.
  - Divisor visual **`↑ Visíveis sem rolar no widget • ↓ Aparecem ao rolar`** após #16 (Fim de Semana) e #7 (Próximos 6 Dias).
  - Barra inline **`Desfazer`** (6s) ao remover uma cidade.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 59s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.6.1`): **NOT RUN**.

## Próximo passo
Instalar a `v0.6.1` por cima da `v0.6.0` e validar o drag-and-drop, o `Desfazer`, o divisor de dobra e a borda inferior da 8ª linha no widget Fim de Semana.
