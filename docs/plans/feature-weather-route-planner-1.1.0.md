---
goal: "Implementar o Gerador de Rotas Climáticas (v1.1.0) sem IA externa na branch develop, mantendo main intacta em v1.0.0/v1.0.1"
version: "1.1.0"
date_created: "2027-01-01"
last_updated: "2027-01-01"
owner: "pitinga"
status: In progress
tags: [feature, routes, maplibre, osrm, valhalla, ibge, kotlin, branch-develop]
---

# Implementation Plan — Gerador de Rotas Climáticas (`v1.1.0`)

Execução autônoma em marcos incrementais na branch **`develop`** (mantendo `main` fechada em `a20f5dd` / `v1.0.0` em `83e8a8c`). Todas as decisões abertas (**D1–D7** em [`ROADMAP.md`](../../ROADMAP.md)) permanecem reversíveis via interfaces/flags de configuração; nenhuma skill de terceiros é instalada antes da aprovação explícita de **D7**, e `versionCode` / `versionName` permanecem inalterados até **D6**.

## 1. Requirements & Constraints
- **REQ-001**: Definir região por **4 cidades âncora** (Convex Hull *Monotone Chain* + buffer configurável + fallback bounding box para pontos colineares).
- **REQ-002**: Definir cidade de **origem** e **destino** (circuito fechado quando iguais; caminho aberto quando diferentes) e lista de **cidades bloqueadas**.
- **REQ-003**: Planejar automaticamente para **Sábado e Domingo** (destacando a *Melhor Janela*) ou data específica escolhida pelo usuário nos próximos 6–7 dias.
- **REQ-004**: Priorizar **temperatura baixa/amena** e **pouca chance de chuva**, com relaxamento progressivo e aviso explícito se toda a região estiver chuvosa/quente.
- **REQ-005**: Obter traçado rodoviário real via cadeia plugável (`Valhalla → OSRM → Haversine`), com cache em disco (TTL 7 dias) e respeito estrito a fair-use.
- **REQ-006**: Exibir mapa interativo com **MapLibre Native Android** + **OpenFreeMap** (claro/escuro), setas direcionais, pinos e cards de clima anti-colisão em 8 direções, clicáveis para detalhe ou bloqueio rápido.
- **REQ-007**: Exportar imagem PNG compartilhável (cabeçalho + mapa + rodapé + legenda + atribuição OSM) via `FileProvider` e abrir rota no Google Maps/Waze.
- **SEC-001**: Nenhum segredo, API key paga ou nome de repositório privado no código ou docs públicos.
- **SEC-002**: Activities novas com `android:exported="false"`, `FileProvider` restrito a `cache/shared_routes/`, links externos validados em HTTPS.
- **SEC-003**: `usesCleartextTraffic="false"` preservado; nenhum GPS/localização obrigatória coletada.
- **CON-001**: `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Kotlin JVM 17, sem IA externa.
- **CON-002**: Pacote `br.com.pitinga.widgetweather.route.*` 100% puro Kotlin JVM (zero `android.*`).
- **CON-003**: Pacotes `ui/**` e `widget/**` sem imports de `CptecParser`, `WeatherParser` ou `widgetweather.forecast.*`.
- **CON-004**: Zero regressão nos widgets existentes (**Fim de Semana** e **Próximos 6 Dias**).

## 2. Implementation Steps

### Phase 0 — Governança e Especificação
- **GOAL-000**: Contratos documentados em `docs/specifications/route-planner-spec.md` e plano indexado.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-001 | Criar `docs/plans/feature-weather-route-planner-1.1.0.md` e indexar em `docs/plans/README.md` | Yes | 2027-01-01 |
| TASK-002 | Criar `docs/specifications/route-planner-spec.md` com contratos, fórmulas, fair-use e ordem de coordenadas | Yes | 2027-01-01 |

### Phase 1 — Catálogo IBGE & Motor Geométrico (`route/` puro JVM)
- **GOAL-001**: Descobrir municípios na região de 4 cidades com `< 35` candidatas balanceadas espacialmente e 100% testes verdes.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-003 | Gerar `app/src/main/assets/br_municipalities.csv` (5.571 municípios IBGE, 238 KB) | Yes | 2027-01-01 |
| TASK-004 | Criar `model/RouteModels.kt`, `route/GeoMath.kt`, `route/MunicipalityCatalog.kt` e testes JUnit | Yes | 2027-01-01 |

### Phase 2 — Pontuação Climática, Planejador, Resumo e Anti-Colisão (`route/` puro JVM)
- **GOAL-002**: Gerar até 3 rotas ranqueadas por dia, *Melhor Janela* e layout anti-colisão em 8 direções, testados em JUnit.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-005 | Criar `RouteWeatherScorer`, `RoutePlanner`, `RouteSummaryFormatter`, `LabelPlacementSolver` e testes | Yes | 2027-01-01 |

### Phase 3 — Roteamento Rodoviário Plugável, Cache e Repositório (`route/` + `data/`)
- **GOAL-003**: Cadeia `Valhalla → OSRM → Haversine`, `PolylineCodec` (5/6), `RouteConfigStore`, `RouteGeometryCache` e `RouteRepository`.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-006 | Implementar providers, codec, cache, config store, repositório, backup rules e testes offline com fixtures | Yes | 2027-01-01 |

### Phase 4 — Tela de Configuração de Rota (`ui/route/`)
- **GOAL-004**: Configuração intuitiva com busca offline nos 5.571 municípios e atalho discreto na `MainActivity`.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-007 | Adicionar entrada em `MainActivity`, criar `MunicipalityPickerDialog`, `RouteConfigActivity`, layouts XML e manifest | Yes | 2027-01-01 |

### Phase 5 — Mapa Interativo MapLibre (`ui/route/`)
- **GOAL-005**: Renderizar rodovia real, setas direcionais, pinos, cards climáticos clicáveis e toggle claro/escuro.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-008 | Embutir `maplibre-gl@5.1.0` em `WebView` endurecido (`route_map.html`), regras R8 `MapBridge` e `RouteMapActivity` | Yes | 2027-01-01 |

### Phase 6 — Exportação PNG, Navegação Externa, Docs e Verificação
- **GOAL-006**: Compartilhamento via `FileProvider`, abertura no Google Maps, política de privacidade, `testDebugUnitTest`, `assembleDebug`, `bundleRelease` e `HANDOFF.md`.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-009 | Implementar `RouteExportComposer`, `file_paths.xml`, `ExternalNavigationLauncher`, atualizar `PRIVACY_POLICY.md`, validar builds e `HANDOFF.md` | Yes | 2027-01-01 |

## 3. Alternatives
- **ALT-001 (aplicada)**: `WebView` endurecido + bundle offline **`maplibre-gl@5.1.0`** (BSD-3-Clause) + OpenFreeMap Liberty/Fiord — adotado após `HTTP 429` do Maven Central no artefato `org.maplibre.gl:android-sdk-opengl:13.8.1`, entregando a mesma cartografia vetorial sem novas dependências Gradle e com AAB significativamente menor.
- **ALT-002 (aplicada)**: Cards climáticos em overlay nativo sincronizado com `map.project([lon, lat])` + `LabelPlacementSolver` em vez de texto WebGL/SDF para preservar emojis coloridos nítidos, clique direto e composição WYSIWYG no PNG exportado.
- **ALT-003 (aplicada)**: Triagem regional em lote via `OpenMeteoSource` (1 request) + mesclagem de cache CPTEC/Open-Meteo nas paradas já presentes nos widgets, evitando dezenas de requests XML por planejamento.

## 4. Dependencies
- **DEP-001**: Assets embarcados `app/src/main/assets/maplibre/` (`maplibre-gl@5.1.0`, BSD-3-Clause, com `LICENSE.txt` incluído). Zero novas dependências Maven/Gradle.
- **DEP-002**: Dataset `br_municipalities.csv` derivado de dados públicos IBGE / `kelvins/municipios-brasileiros` (MIT).
- **DEP-003**: Serviços comunitários sem chave: OpenFreeMap (`tiles.openfreemap.org`), Valhalla FOSSGIS (`valhalla1.openstreetmap.de`), OSRM (`router.project-osrm.org`).

## 5. Files
- `docs/specifications/route-planner-spec.md`, `docs/plans/feature-weather-route-planner-1.1.0.md`, `docs/plans/README.md`
- `app/src/main/assets/br_municipalities.csv`
- `app/src/main/assets/maplibre/{route_map.html,maplibre-gl.js,maplibre-gl.css,LICENSE.txt}`
- `app/src/main/java/br/com/pitinga/widgetweather/model/RouteModels.kt`
- `app/src/main/java/br/com/pitinga/widgetweather/route/*.kt`
- `app/src/main/java/br/com/pitinga/widgetweather/data/Route*.kt`
- `app/src/main/java/br/com/pitinga/widgetweather/ui/route/*.kt`
- `app/src/main/res/layout/activity_route_*.xml`, `app/src/main/res/drawable/bg_*_light.xml`, `app/src/main/res/xml/file_paths.xml`
- `app/src/test/java/br/com/pitinga/widgetweather/route/*.kt`

## 6. Testing
- **TEST-001**: `./gradlew testDebugUnitTest --no-daemon` (30 testes legados + testes unitários de `route/`).
- **TEST-002**: `./gradlew assembleDebug --no-daemon` (compilação Android completa).
- **TEST-003**: `./gradlew bundleRelease --no-daemon` (ou `-x lintVital*` apenas se Maven Central repetir `HTTP 429`), validando R8 + MapLibre.
- **TEST-004**: Auditoria de privacidade e fronteiras arquiteturais via `rg`.

## 7. Risks & Assumptions
- **RISK-001**: Limite de requisições dos servidores públicos Valhalla/OSRM → mitigado com throttle `≥ 1,15 s`, chamada exclusivamente sob ação do usuário, cache em disco por 7 dias e cadeia de fallback.
- **RISK-002**: Aumento do tamanho do AAB pelo SDK nativo do MapLibre → mitigado pelo formato AAB (entrega apenas a ABI do aparelho).
- **RISK-003**: Falha de R8 em classes JNI/anotações MapLibre → mitigado com keep rules em `proguard-rules.pro` e validação via `bundleRelease`.
- **ASSUMPTION-001**: Validação visual final em aparelho físico (Motorola Edge 30) fica pendente de execução humana após revisão.

## 8. Related Specifications / Further Reading
- [`ROADMAP.md`](../../ROADMAP.md) (seção *Planejamento Detalhado — Gerador de Rotas Climáticas*, decisões D1–D7 e auditoria de Skills)
- [`docs/specifications/route-planner-spec.md`](../specifications/route-planner-spec.md)
