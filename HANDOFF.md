# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `7a767c5` (`v0.5.0`)
- **Objetivo autorizado:** Corrigir interferência entre `Lista FDS` e `Lista 6 Dias` e ajustar o espaçamento vertical dos dois widgets no Motorola Edge 30 para caber **exatamente 16 cidades (8 linhas)** na lista dupla e **exatamente 7 cidades** na lista simples, sem pedaço da próxima cidade aparecendo (`v0.5.1`).

## Mudanças realizadas (`v0.5.1`)
- `ui/CitiesActivity.kt`: `addCityFromMatch` captura `targetList = currentListType` antes da chamada assíncrona de geocodificação e só atualiza a tela se a aba ativa ainda for a mesma.
- `data/WeatherRepository.kt`: adicionadas chaves `cities_sig` / `cities_sig_6d` para invalidar cache deslocado sempre que a lista mudar.
- `ui/MainActivity.kt`: `onResume` dispara sincronização de ambos os widgets quando qualquer lista mudar.
- `res/layout/widget_list_row.xml`: altura/margens ajustadas (`paddingTop/Bottom` da linha `2.5dp`, cards `7.5dp`, gap `7dp`) para encaixar exatamente 16 cidades (8 linhas).
- `res/layout/widget_six_day_card.xml`: altura/margens ajustadas (`marginTop/Bottom` `3dp`, padding `6.5dp`, gap `6dp`) para encaixar exatamente 7 cidades.
- `data/WeatherParser.kt`: removido aviso menor de compilador em `shortDayLabelPtBr`.
- `app/build.gradle.kts`: `versionCode = 9`, `versionName = "0.5.1"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 53s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.5.1`): **NOT RUN**.

## Próximo passo
Instalar a `v0.5.1` por cima da `v0.5.0` e validar o isolamento das duas listas e o encaixe exato de 16 cidades (FDS) e 7 cidades (6 Dias).
