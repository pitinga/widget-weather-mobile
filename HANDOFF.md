# Handoff

## Checkpoint atual
- **Data UTC:** 2027-01-01
- **Branch ativa:** `develop` (criada a partir de `main` @ `a20f5dd`)
- **Branch `main`:** mantida intacta em `a20f5dd` (release fechada `v1.0.0` em `83e8a8c` + kit Play Store `v1.0.1`)
- **Objetivo concluído:** Implementação completa das **Fases 0 a 6 do Gerador de Rotas Climáticas (`v1.1.0`)** sem IA externa na branch `develop`, mantendo `versionCode = 34` / `versionName = "1.0.1"` inalterados até decisão **D6**, nenhuma skill de terceiros instalada até **D7** e zero workflows CI disparados.

## Commits entregues em `develop`
1. `9258b91` — `docs(roadmap)`: planejamento detalhado `v1.1.0`, auditoria de 13 Skills e decisões D1–D7 em [`ROADMAP.md`](ROADMAP.md).
2. `27850ab` — `docs+feat(route)` (Fases 0 e 1): [`docs/plans/feature-weather-route-planner-1.1.0.md`](docs/plans/feature-weather-route-planner-1.1.0.md), [`docs/specifications/route-planner-spec.md`](docs/specifications/route-planner-spec.md), catálogo offline `app/src/main/assets/br_municipalities.csv` (5.571 municípios IBGE, 238 KB), `model/RouteModels.kt`, `route/GeoMath.kt`, `route/MunicipalityCatalog.kt` + testes (`GeoMathTest`, `MunicipalityCatalogTest`).
3. `90663de` — `feat(route)` (Fase 2): `route/RouteWeatherScorer.kt`, `route/RoutePlanner.kt` (`2-opt` fechado/aberto, relaxamento progressivo, até 3 estratégias e *Melhor Janela*), `route/RouteSummaryFormatter.kt`, `route/LabelPlacementSolver.kt` (anti-colisão em 8 direções) + testes.
4. `6b11465` — `feat(route)` (Fase 3): `route/PolylineCodec.kt` (precisão 5/6), `route/RouteGeometryProvider.kt`, `route/ValhallaRouteProvider.kt` (`motorcycle`, `exclude_locations`/`exclude_polygons`, throttle `≥ 1,15 s`, retry de gargalo), `route/OsrmRouteProvider.kt`, `route/HaversineFallbackRouteProvider.kt`, `data/RouteConfigStore.kt` (preset Serra Gaúcha), `data/RouteGeometryCache.kt` (SHA-256, TTL 7 dias), `data/RouteRepository.kt`, regras de backup (`backup_rules.xml`, `data_extraction_rules.xml`) + testes offline.
5. `283b77f` — `feat(ui)` (Fase 4): atalho `🗺️ Rotas` em `MainActivity` / `activity_main.xml`, `ui/route/MunicipalityPickerDialog.kt`, `ui/route/RouteConfigActivity.kt`, `res/layout/activity_route_config.xml` e registros `exported="false"` em `AndroidManifest.xml`.
6. *(este commit)* — `feat(map)` (Fases 5 e 6): Android `WebView` endurecido com bundle offline **`maplibre-gl@5.1.0`** (BSD-3-Clause, `assets/maplibre/{route_map.html,maplibre-gl.js,maplibre-gl.css,LICENSE.txt}`) + **OpenFreeMap Liberty/Fiord**, cards climáticos nativos anti-colisão clicáveis (detalhe `Manhã`/`Tarde` + *Bloquear e recalcular*), `ui/route/RouteExportComposer.kt` + `res/xml/file_paths.xml` + `FileProvider` seguro, `ui/route/ExternalNavigationLauncher.kt`, regras R8 `@JavascriptInterface` em `app/proguard-rules.pro`, atualização de [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md), [`ROADMAP.md`](ROADMAP.md), plano e spec.

> **Decisão técnica aplicada (pivô de renderer):** `repo.maven.apache.org` retornou `HTTP 429` para `org.maplibre.gl:android-sdk-opengl:13.8.1` nesta VM. O pivô para `WebView` endurecido + `maplibre-gl@5.1.0` embarcado entrega a mesma cartografia vetorial OpenFreeMap com zero novas dependências Gradle, compatibilidade API 26–36 e apenas **+0,4 MB** no AAB final (**2,0M** vs. **1,6M**).

## Testes e evidências verificadas (`develop`)
- Auditoria de privacidade (`! rg` em `README.md`, `ROADMAP.md`, `HANDOFF.md`, `PRIVACY_POLICY.md`, `docs/`, `app/src/`): **PRIVACY_CLEAN**.
- Fronteira da apresentação (`! rg` para `CptecParser|WeatherParser|widgetweather.forecast.` em `widget/` e `ui/`): **UI_BOUNDARY_CLEAN**.
- Isolamento puro JVM (`! rg "^import android\."` em `route/`): **ROUTE_PURE_JVM_CLEAN**.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL in 1m 4s** — **60/60 testes JUnit (`fail=0, err=0, skip=0`)**:
  - Legados (30): `CptecParserTest` (5), `ForecastMergerTest` (9), `WeatherParserTest` (16).
  - Rotas (30): `GeoMathTest` (6), `MunicipalityCatalogTest` (4), `RoutePlannerTest` (4), `RouteSummaryFormatterTest` (3), `RouteWeatherScorerTest` (3), `LabelPlacementSolverTest` (1), `PolylineCodecTest` (3), `ValhallaRouteProviderTest` (2), `OsrmRouteProviderTest` (2), `FallbackChainRouteGeometryProviderTest` (2).
- `./gradlew bundleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease --no-daemon`: **BUILD SUCCESSFUL in 1m 40s** — R8 minificado gerou `app-release.aab` (**2.0M**) e `mapping.txt` (**9.0M**).

## Itens `NOT RUN` / pendentes de interação humana
- Teste visual e funcional em aparelho físico (**Motorola Edge 30**): **NOT RUN** — validar `RouteConfigActivity`, renderização OpenFreeMap Liberty/Fiord, cards anti-colisão, emojis, *Bloquear e recalcular*, compartilhamento PNG no WhatsApp e abertura no Google Maps.
- `lintVitalRelease` local: **NOT RUN** (Maven Central retornando `HTTP 429` nesta VM ao resolver dependências de lint).
- Workflows CI no GitHub Actions: **NOT RUN** (`[skip ci]` respeitado; `main` mantida em `a20f5dd`).
- **Decisões pendentes em [`ROADMAP.md`](ROADMAP.md):** revisar e confirmar **D1–D7**, em especial **D7** (instalação ou não das Skills de terceiros auditadas) e **D6** (momento de merge de `develop` para `main` e bump de `versionCode`/`versionName`).
- **Trilha `main` — Play Store (`v1.0.1`):** mantida intacta em [`docs/plans/infrastructure-play-store-release-1.0.1.md`](docs/plans/infrastructure-play-store-release-1.0.1.md) (arquitetura de build/assinatura, rebranding nacional, novo ícone adaptativo AMOLED + banner `1024×500` e 1º upload manual no Google Play Console).

## Próximo passo
1. Instalar o APK debug gerado na branch `develop` no **Motorola Edge 30**, abrir `🗺️ Rotas` e revisar o fluxo ponta a ponta (configuração → mapa → alternância Sáb/Dom → bloqueio → PNG → Google Maps).
2. Confirmar/ajustar **D1–D7** em [`ROADMAP.md`](ROADMAP.md) para eventual ajuste fino, instalação das Skills escolhidas e preparação de merge para `main`.
