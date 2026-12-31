# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `a552509` (`v0.7.2`)
- **Objetivo autorizado:** Refinar as prévias do seletor de widgets (de 4 para 6 linhas compactas em ambos os previews) e encurtar `widget_description` para não cortar com `...` (`v0.7.3`).

## Mudanças realizadas (`v0.7.3`)
- `app/build.gradle.kts`: `versionCode = 17`, `versionName = "0.7.3"`.
- `res/layout/preview_widget_weekend.xml`: 6 linhas (12 cidades) compactas.
- `res/layout/preview_widget_six_day.xml`: 6 cidades compactas.
- `res/values/strings.xml`: descrições curtas sem reticências no seletor do Android.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 25s, **0 warnings** (`testDebugUnitTest` UP-TO-DATE — apenas XML e versão alterados).
- Teste visual no seletor de widgets do Motorola Edge 30 (`v0.7.3`): **NOT RUN**.

## Próximo passo
Instalar a `v0.7.3` por cima da `v0.7.2` e validar a proporção final das prévias e descrições no seletor de widgets.
