# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `466f35b` (`v0.6.1`)
- **Objetivo autorizado:** Fechar o espaço vazio abaixo da 8ª linha no widget Fim de Semana (com base no print da `v0.6.1`) e eliminar a troca duplicada de listas dentro de `CitiesActivity`, deixando o escopo da aba principal 100% explícito (`v0.6.2`).

## Mudanças realizadas (`v0.6.2`)
- `app/build.gradle.kts`: `versionCode = 13`, `versionName = "0.6.2"`.
- `res/layout/widget_list_row.xml`: `row` `1.5dp → 2dp`, `card` `6.5dp → 7dp`, `marginTop` `5.5dp → 6dp` (~+20dp nas 8 linhas para preencher o vão acima da legenda).
- `res/layout/activity_main.xml` e `ui/MainActivity.kt`: adicionado rótulo **`Gerenciando: Fim de Semana`** / **`Gerenciando: Próximos 6 Dias`** logo acima dos botões do painel.
- `res/layout/activity_cities.xml` e `ui/CitiesActivity.kt`:
  - Removidas as abas duplicadas `tab_cities_weekend` / `tab_cities_six_day`, `switchList(...)` e `lastRemovedList`.
  - Cabeçalho dinâmico **`Cidades — Fim de Semana`** ou **`Cidades — Próximos 6 Dias`** com subtítulo `Lista exclusiva deste widget • arraste ☰ para ordenar`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 57s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.6.2`): **NOT RUN**.

## Próximo passo
Instalar a `v0.6.2` por cima da `v0.6.1` e validar o preenchimento vertical acima da legenda do widget Fim de Semana e o novo fluxo único `MainActivity → CitiesActivity`.
