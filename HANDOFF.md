# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Tag / Release publicada:** `v0.8.2` (`14c2cc8`, `versionCode 21`)
- **Objetivo autorizado:** Publicar a GitHub Release `v0.8.2` e atualizar `README.md` e `ROADMAP.md` para refletir fielmente o estado atual do projeto.

## Mudanças realizadas
- Tag anotada `v0.8.2` e GitHub Release `Rota Clima RS v0.8.2` publicadas (CI `52884330513` concluído com sucesso).
- `README.md` reescrito por completo (`v0.1.0 → v0.8.2`) com badges, tabela dos dois widgets, motor multi-fonte, guia de instalação/atualização, stack Gradle `9.9.4` + AGP `9.5.3` e arquitetura.
- `ROADMAP.md` e `HANDOFF.md` sincronizados com a `v0.8.2`.

## Testes e evidências
- Apenas documentação alterada neste commit (`README.md`, `ROADMAP.md`, `HANDOFF.md`).
- Último build verificado na `v0.8.2`: `./gradlew testDebugUnitTest assembleDebug --no-daemon` (**BUILD SUCCESSFUL**, 18/18 testes JUnit, 0 avisos no GitHub Actions).

## Próximo passo
Definir próximos itens do roadmap (ex.: upload automático do APK nos Assets das GitHub Releases em tags `v*`, limites de temperatura configuráveis ou tema translúcido).
