# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `c386503` (`v0.5.2`)
- **Objetivo autorizado:** Fechar o espaço vazio restante na parte inferior do widget de Fim de Semana e reformular a usabilidade das telas de gerenciamento (`MainActivity` e `CitiesActivity`) para que qualquer pessoa entenda e use sem contexto técnico (`v0.6.0`).

## Mudanças realizadas (`v0.6.0`)
- `res/layout/widget_list_row.xml`: ajuste fino (`row` `2dp`, `card` `7dp`, gap `6dp`) para fechar o espaço vazio abaixo da 8ª linha (16 cidades).
- `res/drawable/bg_panel.xml`: superfície de card sutil para os painéis de gerenciamento.
- `res/layout/activity_main.xml` e `ui/MainActivity.kt`:
  - Cabeçalho limpo (`Atualizado DD/MM às HH:mm • datas`) + botão **`?`** com diálogo de ajuda explicando widgets, listas independentes, cores e fontes (`CPTEC/INPE 60% + Open-Meteo 40%`).
  - Painel de ações claro abaixo das abas com contagem e capacidade (`16 cabem sem rolar` / `7 cabem sem rolar`) e botões **`Editar cidades`**, **`Atualizar`** e **`+ Na tela inicial`**.
- `res/layout/activity_cities.xml`, `res/layout/item_city_search_result.xml`, `res/layout/item_city_manage.xml` e `ui/CitiesActivity.kt`:
  - Removidos jargões/IDs (`Cidades (CPTEC)` → `Editar Cidades`, sem `CPTEC ID` nos cards).
  - Abas idênticas à tela principal (`Fim de Semana` / `Próximos 6 Dias`).
  - Fluxo claro: **`Adicionar`** / **`Na lista`**, **`Fechar busca`**, **`Concluir`** (com aviso de salvamento automático) e **`Restaurar padrão`** com confirmação.
- `app/build.gradle.kts`: `versionCode = 11`, `versionName = "0.6.0"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 1m 04s, **0 warnings**.
- JUnit: **18 testes (`CptecParserTest`: 5, `WeatherParserTest`: 13), 0 falhas, 0 erros, 0 ignorados**.
- Teste visual em aparelho físico Motorola Edge 30 (`v0.6.0`): **NOT RUN**.

## Próximo passo
Instalar a `v0.6.0` por cima da `v0.5.2`, validar as novas telas de gerenciamento (`MainActivity` e `CitiesActivity`) e o encaixe final da 8ª linha no widget de Fim de Semana.
