# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `556c2da` (`v0.8.1`)
- **Objetivo autorizado:** Adicionar mais uma linha de exemplo em cada prévia do seletor de widgets (4 linhas / 8 cidades em Fim de Semana; 4 cidades em Próximos 6 Dias) para fechar o espaço vazio acima da legenda (`v0.8.2`).

## Mudanças realizadas (`v0.8.2`)
- `app/build.gradle.kts`: `versionCode = 21`, `versionName = "0.8.2"`.
- `res/layout/preview_widget_weekend.xml`: 4 linhas `wrap_content` compactas (8 cidades).
- `res/layout/preview_widget_six_day.xml`: 4 cidades `wrap_content` compactas.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 46s (`testDebugUnitTest` UP-TO-DATE — apenas XML de prévias e versão alterados).
- Teste visual no seletor de widgets do Motorola Edge 30 (`v0.8.2`): **NOT RUN**.

## Próximo passo
Instalar `rota-clima-rs-v0.8.2.apk` e confirmar o fechamento do espaço acima da legenda nas duas prévias.
