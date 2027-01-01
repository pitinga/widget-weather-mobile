# Roadmap

## Objetivo
Oferecer um aplicativo Android nativo, leve e gratuito com widgets de previsão do tempo otimizados para telas AMOLED 20:9 (**Motorola Edge 30**) e rotas/cidades do Rio Grande do Sul.

## Concluído (`v0.1.0` → `v1.0.1`)
- **Dois widgets nativos roláveis (`ListView`):** **Fim de Semana** (2 cidades/linha, até 16 visíveis sem rolar + modo *Domingo (Hoje)*) e **Próximos 6 Dias** (1 cidade/linha, até 7 visíveis sem rolar), com toque no card abrindo a aba correspondente.
- **Visual `v1.0.x`:** cards sem numeração com título e badge sobrepostos à borda superior, `Sábado`/`Domingo` sem `:`, chuva empilhada por extenso (`Manhã:` / `Tarde:`), espaçamento interno refinado e cabeçalho ajustado para nomes longos (`São Francisco de Paula`).
- **Arquitetura desacoplada (`forecast/`):** camada de apresentação (`ui/`, `widget/`) isolada de fontes, parsers e merge; **CPTEC/INPE (60%)** + **Open-Meteo (40% — consenso diurno ECMWF/GFS/ICON)**, busca unificada deduplicada (`fetchAllSnapshots`), retry automático, hierarquia monotônica de ícones, fallback CPTEC-only seguro (`--%`) e cache resolvido offline.
- **Listas de cidades independentes:** busca de municípios brasileiros no CPTEC, reordenação arrastando (`☰`), **Desfazer** inline e divisor de dobra do widget.
- **Atualização flexível:** botão `↻` no widget com feedback instantâneo e rodapé limpo (`datas • HH:mm • <Fontes>`), mais **intervalo automático configurável** (`15 min`, `30 min`, `1h`, `2h`, `6h`, `Manual`) e versão visível no gerenciador.
- **UX & Identidade:** Edge-to-Edge (`WindowInsets` + `ime`), tokens Material 3, acessibilidade WCAG 2.2 AA (`≥ 48 dp`), ícone adaptativo e prévias compactas `4 × 2` no seletor de widgets.
- **Qualidade, Docs & Release:** Gradle `9.9.4` (Wrapper) + AGP `9.5.3` (Kotlin integrado), JDK 21 LTS, **30 testes unitários**, assinatura persistente via Secrets, guia de revisão visual por IA, `README.md` com capturas reais e GitHub Release `v1.0.0` (com link direto para o APK assinado no CI).
- **Google Play Store (AAB):** `compileSdk` / `targetSdk = 36` (Android 16), R8 (`isMinifyEnabled` + `isShrinkResources` + `mapping.txt`), `usesCleartextTraffic="false"`, regras de backup Android 12–16, workflow `.github/workflows/android-play-aab.yml` com assinatura verificada (`jarsigner -verify -strict`) e publicação opcional via `workflow_dispatch`, `PRIVACY_POLICY.md`, ativos gráficos (`512×512` e `1024×500`), `distribution/whatsnew/whatsnew-pt-BR` e `docs/guides/play-store-publishing.md`.

## Próximas evoluções (proposta)
- Primeiro envio manual do `.aab` no Google Play Console e ativação do `PLAY_SERVICE_ACCOUNT_JSON` para uploads automáticos via `workflow_dispatch`.
- Publicação automática do `.apk` nos *Assets* da GitHub Release ao criar tags `v*`.
- Ajuste personalizado dos limites de temperatura das cores (hoje fixos em `< 25°C` / `25–30°C` / `> 30°C`).
- Opção de tema translúcido/opacidade configurável nos widgets.
- Notificação resumida opcional na sexta-feira com destaque para chuva forte (`> 60%`).

## Planejamento Detalhado — Gerador de Rotas Climáticas (`v1.1.0` • branch `develop`)

### 1. Status e Contexto
- **Status:** Proposta detalhada aguardando análise e aprovação das decisões **D1–D7** (nenhum código implementado e nenhuma skill instalada ainda).
- **Isolamento:** Trabalho isolado na branch `develop`, mantendo `main` fechada em `v1.0.0` (`83e8a8c`) / preparação Play Store `v1.0.1` (`a20f5dd`).

### 2. Escopo e Requisitos do Usuário (Zero IA Externa)
- **Região por 4 cidades âncora:** o usuário escolhe 4 cidades para delimitar a região de busca no mapa.
- **Origem e destino:** escolha explícita de cidade de origem e destino (iguais = circuito fechado/bate-volta; diferentes = viagem ponto-a-ponto).
- **Cidades bloqueadas:** lista de cidades por onde o usuário não quer passar.
- **Dia da viagem:** padrão é montar roteiro automaticamente para **Sábado e Domingo**, destacando a *Melhor Janela*, com opção de selecionar qualquer outro dia disponível na previsão.
- **Critério climático padrão:** **temperatura baixa/amena** e **pouca chance de chuva**.
- **Saída visual e navegação:** gerar múltiplas rotas possíveis e exibir em **mapa rodoviário real** (estilo cartográfico com relevo, rios, rodovias, setas direcionais, pinos, cards de clima sem sobreposição, cabeçalho, rodapé com resumo e legenda), com exportação em imagem compartilhável e abertura no Google Maps/Waze.
- **Restrições globais:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Kotlin JVM 17, sem IA externa, sem API keys pagas, lógica pura em `route/` (zero `android.*`, 100% testável em JUnit), camada de apresentação (`ui/route/`) isolada, zero regressão nos widgets existentes e build `bundleRelease` com R8 funcional.

### 3. Etapa 0 — Seleção e Auditoria de Skills (coleta: 2026-12-31)
- **Inventário atual vs. lacunas:** já há cobertura para Gradle, Java/JVM, segurança/Trail of Bits, GitHub, governança e Superpowers. As lacunas reais para esta feature (Kotlin + **Android Views/XML + Coroutines**, sem Jetpack Compose) são: **MapLibre Native Android** (paridade Native vs. GL JS, cartografia, ícones/sprites, fontes de tiles), **memória de `Bitmap`**, **regras R8/ProGuard** para SDK nativo, **segurança de `Intent`/`FileProvider`**, **concorrência Kotlin/Coroutines**, **UX Material Design 3** (independente de Compose) e **roteamento OSM (Valhalla/OSRM) + catálogo IBGE**.
- **Auditoria somente leitura nos repositórios originais (nenhuma skill instalada até aprovação de D7):**

| Domínio | Repositório (origem) | Caminho do `SKILL.md` | Ref / Licença | Segurança / Scripts | Aderência ao app | Decisão |
|---|---|---|---|---|---|---|
| **MapLibre** | `maplibre/maplibre-agent-skills` (org oficial MapLibre) | `skills/maplibre-native-gl-js-parity/SKILL.md` | `53afed3672` • MIT | Markdown puro; 0 scripts na pasta da skill | **Crítica** — lista propriedades ignoradas silenciosamente no MapLibre Native Android (`v13.7+`) | **RECOMENDAR** |
| **MapLibre** | `maplibre/maplibre-agent-skills` | `skills/maplibre-cartography/SKILL.md` | `53afed3672` • MIT | Markdown puro; 0 scripts na pasta | **Alta** — hierarquia visual de linhas, escudos rodoviários e rótulos | **RECOMENDAR** |
| **MapLibre** | `maplibre/maplibre-agent-skills` | `skills/maplibre-sprites-icons/SKILL.md` | `53afed3672` • MIT | Markdown puro; 0 scripts na pasta | **Alta** — pinos, setas direcionais (`>`) e `addImage` com bitmaps | **RECOMENDAR** |
| **MapLibre** | `maplibre/maplibre-agent-skills` | `skills/maplibre-tile-sources/SKILL.md` | `53afed3672` • MIT | Markdown puro; 0 scripts na pasta | **Alta** — OpenFreeMap, GeoJSON vs. vector tiles e políticas de uso | **RECOMENDAR** |
| **Android (Memória)** | `android/skills` (org oficial Android/Google) | `performance/bitmap-memory-analyzer/SKILL.md` | `c3391a1fd0` • Apache-2.0 | Markdown puro (menção a `base64` é apenas doc) | **Alta** — evita OOM ao renderizar cards de clima + `snapshot` PNG do mapa | **RECOMENDAR** |
| **Android (Segurança)** | `android/skills` | `security/android-intent-security/SKILL.md` | `c3391a1fd0` • Apache-2.0 | Markdown puro | **Alta** — `FileProvider`, `ACTION_SEND` e deep links Maps/Waze | **RECOMENDAR** |
| **Android (R8)** | `android/skills` | `performance/r8-analyzer/SKILL.md` | `c3391a1fd0` • Apache-2.0 | Possui 2 scripts Python locais (não executar sem revisão) | **Média-Alta** — valida regras R8 para não remover classes JNI do MapLibre | **RECOMENDAR (somente leitura)** |
| **Android Edge-to-Edge** | `android/skills` | `system/edge-to-edge/SKILL.md` | `c3391a1fd0` • Apache-2.0 | Markdown puro | **Baixa** — focado em Jetpack Compose; `WindowInsets` já tratado em Views | **ADIAR** |
| **Kotlin Concurrency** | `chrisbanes/skills` | `skills/kotlin-concurrency-and-flow/SKILL.md` | `4eb304e1f8` • Apache-2.0 | Markdown puro na pasta da skill | **Alta** — escopos, cancelamento e chamadas paralelas clima + rota | **RECOMENDAR** |
| **Android UX M3** | `rcosteira79/android-skills` | `plugins/android-skills/skills/android-ux/SKILL.md` | `fa39ae26f2` • MIT | Markdown puro na pasta da skill | **Média-Alta** — alvos de toque, contraste e padrões M3 (independente de Compose) | **ADAPTAR / RECOMENDAR** |
| **OSM / GIS** | `jaakla/openmapstack-skills` | `skills/osm-data-analysis/SKILL.md` | `80623f25e7` • MIT | Foco Python/DuckDB/PostGIS/QGIS | **Baixa** — não cobre cliente Android OSRM/Valhalla | **REJEITAR** |
| **OSM Data** | `Getty/skills` | `data-sources-and-standards/openstreetmap-data/SKILL.md` | `3f330e1922` • Artistic-2.0 | Repositório pequeno (8★), licença Artistic-2.0 | **Baixa** — genérica demais para roteamento mobile | **REJEITAR** |
| **Valhalla / OSRM / IBGE** | *(sem skill externa madura)* | `docs/specifications/route-planner-spec.md` (ou skill autoral `osm-routing-android`) | Própria | Zero dependência externa | **Crítica** — fair-use, `exclude_locations`/`exclude_polygons`, fallback e TSP climático | **CRIAR SPEC PRÓPRIA** |

### 4. Arquitetura Técnica Detalhada
- **Região por 4 cidades (`GeoMath` + catálogo offline):**
  - **Convex Hull (*Monotone Chain*)** das 4 cidades âncora para eliminar auto-interseção quando escolhidas em ordem cruzada.
  - **Buffer configurável** (padrão `+10 km`) ao redor do polígono para incluir cidades próximas às bordas; origem/destino fora do polígono entram como extremidades sem exigir expansão de toda a área.
  - **Catálogo offline dos 5.570 municípios brasileiros** (dados oficiais IBGE) em `app/src/main/assets/br_municipalities.csv` (`ibgeId,name,uf,lat,lon`, ~220 KB, leitura `< 20 ms`), cobrindo o Brasil inteiro sem depender de rede.
  - **Amostragem espacial determinística (`≤ 35` cidades):** aplicada quando o polígono abrange regiões muito extensas, priorizando cidades salvas pelo usuário + distribuição espacial antes da consulta climática em lote.
- **Origem, Destino e Cidades Bloqueadas (2 níveis):**
  - `origin == destination`: **circuito fechado (bate-volta)** com *Nearest Neighbor* + `2-opt` em loop + ordenação angular + penalização de sobreposição de trechos (subir por uma rodovia e voltar por outra).
  - `origin != destination`: **caminho aberto** com extremidades fixas (`2-opt` aberto).
  - **Nível 1 (Planejador local):** cidades bloqueadas são removidas imediatamente das paradas candidatas.
  - **Nível 2 (Roteador rodoviário):**
    - **Primário — Valhalla público FOSSGIS** (`https://valhalla1.openstreetmap.de/route`, `costing: "motorcycle"`, `exclude_unpaved: true` opcional) com **`exclude_locations` / `exclude_polygons`** (~2–3 km ao redor da cidade bloqueada) para a rodovia contornar a cidade.
    - **Fallback — OSRM público** (`router.project-osrm.org`) com auditoria geométrica ponto-segmento da polyline contra as cidades bloqueadas (tenta desvio ou exibe alerta transparente se passar `< 5 km`).
    - **Fallback offline — Haversine** (estimativa linear sinalizada).
    - **Fair-use obrigatório:** chamadas somente sob ação explícita do usuário (nunca em `WorkManager`), intervalo mínimo `≥ 1,15 s` entre requisições, header `X-Client-Id` / `User-Agent` explícito e cache em disco com TTL de **7 dias** por hash dos waypoints + bloqueadas.
- **Dias da Viagem e Motor Climático Determinístico:**
  - **Padrão Sábado e Domingo:** monta roteiros para ambos os dias em abas e destaca automaticamente a *Melhor Janela* (ex.: `Domingo (20/12) - Melhor Janela`), permitindo também escolher qualquer dia dos próximos 6–7 dias.
  - **Fontes integradas:** triagem em lote (1 request) via `OpenMeteoSource` para até 35 candidatas; enriquecimento CPTEC/Open-Meteo (60/40) via `ForecastAggregator` nas paradas finais para alinhar temperaturas com os widgets.
  - **Fórmula determinística de score:**
    - **Chuva (55%):** penaliza `max(manhã, tarde)` e severidade (`STORM` > `RAIN` > `SHOWERS`); limiar suave padrão `≤ 40%`.
    - **Temperatura baixa/amena (35%):** pontuação máxima na faixa ideal configurável (`12°C–24°C`), penalizando `> 25°C` e fortemente `> 30°C`.
    - **Geometria e distância alvo (10%):** privilegia circuitos dentro da faixa padrão (`150–320 km`, `4–8 paradas`).
  - **Saída:** até **3 alternativas ranqueadas por dia** (*Recomendada*, *Mais Seca*, *Mais Fresca / Curta*) + resumo textual determinístico em português no rodapé (`RouteSummaryFormatter`).
- **Mapa Interativo e Exportação:**
  - **SDK:** `org.maplibre.gl:android-sdk:13.8.1` (BSD, sem chave) + estilo cartográfico gratuito **OpenFreeMap Liberty** (`https://tiles.openfreemap.org/styles/liberty`, com relevo, rios e escudos `BR-`/`RS-`).
  - **Camadas:** polígono opcional da região, `LineLayer` contorno `#9A3412` + linha principal `#F97316`, `SymbolLayer` com setas direcionais (`>`) ao longo da rota, pinos de parada, marcador de origem/destino e marcação discreta de bloqueadas.
  - **Anti-colisão:** `LabelPlacementSolver` em 8 direções (`N, NE, L, SE, S, SO, O, NO`) sobre a projeção de tela para os cards brancos de clima (`Nome + ícone + mín/máx`).
  - **Interações:** alternar dia/alternativa, tocar em parada para ver `Manhã`/`Tarde` ou bloquear e recalcular na hora, exportar PNG/JPG (`map.snapshot` + `Canvas` com cabeçalho, rodapé, legenda e atribuição `© OpenStreetMap • OpenFreeMap`) via `FileProvider` (`ACTION_SEND`) e abrir no Google Maps/Waze.

### 5. Plano de Implementação Faseado (Fases 0 a 6)
- **Fase 0 — Governança, Skills e Especificação:** fechar decisões **D1–D7**; instalar/registrar skills aprovadas conforme D7; criar `docs/plans/feature-weather-route-planner-1.1.0.md` (seguindo `docs/plans/TEMPLATE.md`), indexar em `docs/plans/README.md` e criar `docs/specifications/route-planner-spec.md`.
- **Fase 1 — Catálogo IBGE e Motor Geométrico (`route/` puro JVM):** criar `app/src/main/assets/br_municipalities.csv`, `model/RouteModels.kt`, `route/GeoMath.kt`, `route/MunicipalityCatalog.kt`, `GeoMathTest.kt` e `MunicipalityCatalogTest.kt`. Verificação: `./gradlew testDebugUnitTest --tests "*.route.*"`.
- **Fase 2 — Pontuação Climática, Planejador e Resumo (`route/` puro JVM):** criar `route/RouteWeatherScorer.kt`, `route/RoutePlanner.kt`, `route/RouteSummaryFormatter.kt`, `RouteWeatherScorerTest.kt`, `RoutePlannerTest.kt` e `RouteSummaryFormatterTest.kt`.
- **Fase 3 — Roteamento Rodoviário Plugável, Cache e Repositório (`route/` + `data/`):** criar `route/RouteGeometryProvider.kt`, `route/PolylineCodec.kt` (Polyline5/6), `route/ValhallaRouteProvider.kt`, `route/OsrmRouteProvider.kt`, `route/HaversineFallbackRouteProvider.kt`, `data/RouteConfigStore.kt`, `data/RouteGeometryCache.kt`, `data/RouteRepository.kt`; atualizar `res/xml/backup_rules.xml` e `res/xml/data_extraction_rules.xml` (incluir `route_config_prefs.xml`, excluir `route_geometry_cache`); criar testes offline com fixtures JSON reais.
- **Fase 4 — Tela de Configuração de Rota (`ui/route/`):** adicionar atalho "Planejar Rota" em `MainActivity.kt` / `activity_main.xml`; criar `ui/route/RouteConfigActivity.kt`, `ui/route/CityPickerDialogFragment.kt` e layouts XML; registrar `RouteConfigActivity` e `RouteMapActivity` em `AndroidManifest.xml` (`exported="false"`).
- **Fase 5 — Mapa Interativo MapLibre e Anti-Colisão (`ui/route/`):** adicionar `org.maplibre.gl:android-sdk:13.8.1` em `app/build.gradle.kts`; atualizar regras R8 em `app/proguard-rules.pro`; criar `route/LabelPlacementSolver.kt` + `LabelPlacementSolverTest.kt`, `ui/route/RouteCardBitmapRenderer.kt` e `ui/route/RouteMapActivity.kt` + `activity_route_map.xml`.
- **Fase 6 — Exportação da Imagem, Navegação Externa e QA Final:** criar `ui/route/RouteExportComposer.kt`, `res/xml/file_paths.xml` + `FileProvider` seguro (`exported="false"`, `grantUriPermissions="true"`) no `AndroidManifest.xml` e `ui/route/ExternalNavigationLauncher.kt`; atualizar `PRIVACY_POLICY.md`, `README.md` e `HANDOFF.md`; validar `./gradlew testDebugUnitTest assembleDebug --no-daemon`, `./gradlew bundleRelease --no-daemon` e QA visual em aparelho físico (Motorola Edge 30).

### 6. Review Focus — 5 Modos de Falha Críticos (com testes obrigatórios)
1. **4 cidades colineares ou em ordem cruzada:** Convex Hull evita auto-interseção; se área for quase nula, aplica fallback de bounding box com margem mínima de `20 km`.
2. **Região muito extensa (`> 80` municípios):** amostragem espacial limita a `≤ 35` candidatas antes de consultar Open-Meteo em lote, evitando URLs extensas e timeouts.
3. **Região 100% chuvosa ou quente:** relaxamento progressivo de limiares garante retorno da melhor opção disponível com banner explícito (*"Previsão desfavorável na região — exibindo a opção menos chuvosa"*).
4. **Cidade bloqueada em gargalo rodoviário único:** se o roteador retornar "sem rota" ao excluir a cidade, refaz sem bloqueio rígido e alerta explicitamente qual cidade não pôde ser contornada.
5. **Queda/rate-limit de Valhalla/OSRM ou offline + memória de bitmaps / R8:** cadeia Valhalla → OSRM → Haversine + cache local + reciclagem de bitmaps + validação das regras R8 no `bundleRelease`.

### 7. Decisões de Projeto em Aberto (D1–D7)

| ID | Decisão | Opção (A — Recomendado) | Opção (B — Alternativa) |
|---|---|---|---|
| **D1** | Origem das cidades dentro da região das 4 cidades | Catálogo offline IBGE (5.570 municípios, ~220 KB) + prioridade para cidades salvas | Apenas cidades já cadastradas nas listas dos widgets |
| **D2** | Motor de traçado rodoviário + bloqueio real | Valhalla público FOSSGIS (`motorcycle` + `exclude_locations`/`exclude_polygons`) → OSRM → Haversine, com cache local | Apenas OSRM público (bloqueia parada, mas sem desvio nativo na rodovia) |
| **D3** | Padrão "Sábado e Domingo" | Dois bate-voltas independentes em abas destacando a *Melhor Janela* | Incluir modo de 2 dias com pernoite já na v1 |
| **D4** | Estilo visual do mapa | Mapa claro cartográfico (`OpenFreeMap Liberty`) igual à referência + toggle opcional para tema escuro | Mapa escuro AMOLED como padrão |
| **D5** | Fonte de clima na tela de rotas | Híbrido: Open-Meteo em lote para triar a região + mesclagem CPTEC (60/40) nas paradas finais | Somente Open-Meteo na tela de rotas (mais rápido, pode divergir 1–2°C dos widgets) |
| **D6** | Estratégia de branch e release | *(branch `develop` criada mantendo `main` fechada)* — seguir `v1.1.0` após publicação da `v1.0.1` na Play Store | Incorporar antes da 1ª publicação na Play Store |
| **D7** | Destino das Skills selecionadas (Etapa 0) | Repositório central de skills do usuário (com pin de commit + catálogo de proveniência) | Apenas localmente em `.agents/skills/` neste repositório (ou usar docs oficiais sem instalar agora) |

