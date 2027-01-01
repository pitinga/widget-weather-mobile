# Implementation plans

Detalhe implementações complexas e autorizadas: requisitos, fases atômicas, dependências, arquivos, testes, riscos, rollback e critérios mensuráveis. Use TEMPLATE.md e nome purpose-component-version.md (feature, upgrade, refactor, data, infrastructure, process, architecture ou design). Esta pasta adapta /plan/ upstream à convenção docs/plans. IDs únicos por declaração; referências podem repetir. Use create-implementation-plan/update-implementation-plan; atualize com evidências reais e preserve histórico. Não duplique fila oficial, autorize paralelismo ou declare aprovação. Consulte antes da execução e revise ao final.

## Planos ativos
- [infrastructure-play-store-release-1.0.1.md](infrastructure-play-store-release-1.0.1.md) — Preparação AAB/Google Play (`v1.0.1`, `targetSdk 36`, R8), decisões pendentes de repositório privado, chaves, rebranding nacional e novo ícone.
- [feature-weather-route-planner-1.1.0.md](feature-weather-route-planner-1.1.0.md) — Gerador de Rotas Climáticas (`v1.1.0`, branch `develop`): catálogo offline IBGE, `GeoMath`, score climático, Valhalla/OSRM/Haversine, MapLibre + OpenFreeMap e exportação PNG.
