# Route Planner Technical Specification (`v1.1.0`)

## 1. Contratos de Dados
- **`GeoPoint(latitude, longitude)`**: coordenada WGS-84.
- **`Municipality(ibgeId, name, uf, latitude, longitude, cptecId)`**: município brasileiro offline carregado de `app/src/main/assets/br_municipalities.csv`.
  - **Atribuição de dados:** derivado de dados públicos do **IBGE**, empacotados via dataset aberto [`kelvins/municipios-brasileiros`](https://github.com/kelvins/municipios-brasileiros) (licença **MIT**).
- **`RouteConfig`**: 4 cidades âncora (`regionAnchors`), `origin`, `destination` (`isRoundTrip = origin.ibgeId == destination.ibgeId`), `blockedIbgeIds`, `dayMode` (`WEEKEND` padrão ou `SPECIFIC_DATE`), `criteria` (`RouteCriteria`), `useOnlySavedCities`.
- **`PlannedRoute`**: `strategy`, `isoDate`, `dayLabel`, `stops`, `geometry` (`RouteGeometry`), métricas agregadas (`averageScore`, `averageMaxTempC`, `maxRainPct`), `summaryText` determinístico em PT-BR e `relaxedWeatherWarning` opcional.
- **`DayRouteBundle` / `RoutePlanResult`**: agrupa até 3 alternativas (*Rota Recomendada*, *Mais Seca*, *Mais Fresca*) por dia e marca `isBestWindow = true` no dia com maior score médio.

## 2. Ordem de Coordenadas (Contrato Crítico)
| Sistema / API | Ordem | Precisão / Formato |
|---|---|---|
| `GeoPoint` / `Municipality` (interno) | `(latitude, longitude)` | Double WGS-84 |
| Valhalla `locations` / `exclude_locations` | `{"lat": ..., "lon": ...}` | JSON Double |
| Valhalla `exclude_polygons` | `[[lon, lat], ...]` | Anel fechado GeoJSON |
| Valhalla `trip.legs[*].shape` | Encoded Polyline **6** (`1e6`) | `PolylineCodec.decode(shape, 6)` |
| OSRM URL waypoints | `{lon},{lat};{lon},{lat}` | String decimal `.` |
| OSRM `geometry` (`geometries=polyline6`) | Encoded Polyline **6** (`1e6`) | `PolylineCodec.decode(shape, 6)` |
| MapLibre GL JS `LngLat` / GeoJSON `Point` | `[longitude, latitude]` | Array JSON `[lon, lat]` |

## 3. Fórmula Determinística de Pontuação Climática
- **Chuva (`rainScore`, 0..100):** usa `peakRain = max(morningRainProbability, afternoonRainProbability)` (ou `rainProbability` quando `!hasRainProbability`), com penalidade linear `100 - peakRain * 1.15` (limitado `0..100`) e penalização extra por severidade (`STORM: -25`, `RAIN: -15`, `SHOWERS: -8`).
- **Temperatura (`tempScore`, 0..100):**
  - Dentro de `[idealMinTempC, idealMaxTempC]` (padrão `12°C..24°C`): `92..100` (leve preferência por máximas mais frescas dentro da faixa).
  - Acima de `idealMaxTempC`: decaimento linear (`-6/°C` até `30°C` e `-10/°C` acima de `30°C`).
  - Abaixo de `idealMinTempC`: decaimento suave (`-4/°C`).
- **Condição diurna (`condScore`, 0..100):** `CLEAR=100`, `PARTLY_CLOUDY=92`, `CLOUDY=78`, `FOG=68`, `SHOWERS=45`, `RAIN=25`, `STORM=5`.
- **Pesos por estratégia:**
  - `RECOMMENDED`: `0.55 * rain + 0.35 * temp + 0.10 * cond`
  - `DRIEST`: `0.75 * rain + 0.15 * temp + 0.10 * cond`
  - `COOLEST_SHORT`: `0.35 * rain + 0.55 * temp + 0.10 * cond`
- **Relaxamento progressivo (região 100% chuvosa/quente):**
  1. Filtro estrito: `peakRain <= maxAcceptableRainPct` e `maxTemp <= idealMaxTempC + 4`.
  2. Se `< minStops - 2` cidades passarem, relaxa para `peakRain <= 65%` e `maxTemp <= idealMaxTempC + 8`.
  3. Se ainda insuficiente, utiliza as cidades melhor pontuadas disponíveis e preenche `relaxedWeatherWarning` para exibição transparente na interface.

## 4. Geometria da Região e Roteamento
- **Convex Hull (*Monotone Chain*):** ordena e envolve as 4 cidades âncora sem auto-interseções mesmo se selecionadas em ordem cruzada.
- **Fallback colinear:** se `< 3` vértices não colineares ou área `< 25 km²`, gera bounding box com margem de `20 km`.
- **Amostragem espacial:** se o polígono (com buffer padrão `+10 km`) contiver `> 35` municípios, preserva `origin`, `destination` e cidades favoritas do usuário e completa até `35` via *farthest-point sampling*.
- **Circuito fechado (`origin == destination`):** ordenação angular + `2-opt` em loop fechado.
- **Caminho aberto (`origin != destination`):** inserção pelo menor custo + `2-opt` aberto preservando extremidades.

## 5. Política de Fair-Use e Resiliência
- **Valhalla público FOSSGIS** (`https://valhalla1.openstreetmap.de/route`):
  - Somente sob ação explícita do usuário (nunca em `WorkManager`).
  - Throttle mínimo de **`1.150 ms`** entre requisições.
  - Headers: `User-Agent: rota-clima-rs/1.1.0-dev` e `X-Client-Id: rota-clima-android`.
  - Se retornar HTTP 400/422 com exclusões, tenta 1 vez sem `exclude_locations`/`exclude_polygons` e audita proximidade (`< 5 km`) para exibir aviso explícito.
- **OSRM público** (`https://router.project-osrm.org/route/v1/driving/`): fallback imediato caso Valhalla falhe, com auditoria geométrica ponto-segmento contra cidades bloqueadas.
- **Haversine offline:** fallback final sempre disponível (fator rodoviário `1,28×`, velocidade média `58 km/h`).
- **Cache em disco:** JSON em `cacheDir/route_geometry_cache/` com chave SHA-256 (waypoints + bloqueadas + `excludeUnpaved`), TTL de **7 dias** e limite de 50 arquivos.
- **OpenFreeMap + MapLibre GL JS 5.1.0:** renderizado em Android `WebView` endurecido (`allowFileAccess=false`, `allowContentAccess=false`, `MIXED_CONTENT_NEVER_ALLOW`, origem virtual `https://appassets.androidplatform.net/assets/maplibre/` com whitelist de 3 arquivos locais) e licença BSD-3-Clause embarcada em `assets/maplibre/LICENSE.txt`. Estilo padrão `https://tiles.openfreemap.org/styles/liberty` (alternativa escura `https://tiles.openfreemap.org/styles/fiord`), com atribuição obrigatória **`© OpenStreetMap • OpenFreeMap`** no mapa e na imagem exportada.
  - **Motivo do pivô (vs. MapLibre Native AAR):** `repo.maven.apache.org` retornou `HTTP 429` no ambiente de build para `org.maplibre.gl:android-sdk-opengl:13.8.1`; o bundle offline MapLibre GL JS 5.1.0 entrega a mesma cartografia vetorial OpenFreeMap com zero novas dependências Gradle, compatibilidade universal API 26–36 e AAB muito menor.
