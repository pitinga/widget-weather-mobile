# Changelog

## [1.0.1] - 2026-12-31
### Added
- **Workflow de AAB para a Google Play Store (`.github/workflows/android-play-aab.yml`):**
  - Disparado em tags `v*` ou manualmente (`workflow_dispatch`), com `publish_to_play` (`default: false`), `play_track` (`internal` por padrão) e `release_status` (`draft` por padrão).
  - Usa keystore dedicada `PLAY_UPLOAD_KEYSTORE_*` se configurada, com fallback automático para `ANDROID_KEYSTORE_*`; falha imediatamente se ausente (nunca gera `.aab` sem assinatura).
  - Roda testes unitários, compila `bundleRelease`, valida a assinatura com `jarsigner -verify -strict`, publica os artefatos versionados (`rota-clima-rs-v<versão>-vc<versionCode>.aab` e `-mapping.txt`) por 90 dias e suporta upload via `r0adkll/upload-google-play@v1.1.5` (pinado por SHA).
- **Kit completo de publicação na Play Store:**
  - `PRIVACY_POLICY.md` (PT-BR e resumo EN)
  - `distribution/whatsnew/whatsnew-pt-BR` (≤ 500 caracteres)
  - `docs/play-store/ic_launcher_512.png` (`512×512`) e `docs/play-store/feature-graphic-1024x500.png` (`1024×500`)
  - `docs/guides/play-store-publishing.md` (checklist, textos prontos da ficha, respostas de *Data Safety*, primeiro envio manual e setup de Service Account), indexado em `docs/guides/README.md`.

### Changed
- **Conformidade Google Play 2026 e endurecimento de release (`app/build.gradle.kts`, `app/proguard-rules.pro`, `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`):**
  - `compileSdk` e `targetSdk` atualizados para **`36`** (Android 16), `versionCode = 34`, `versionName = "1.0.1"`.
  - Habilitados `isMinifyEnabled = true`, `isShrinkResources = true` e `isDebuggable = false` no build `release`, com regras R8 preservando `SourceFile,LineNumberTable`, `WeatherWorker` e `widget.**`.
  - Adicionados `android:usesCleartextTraffic="false"`, `backup_rules.xml` e `data_extraction_rules.xml` (preservando `cities_prefs.xml` e `weather_sync_prefs.xml` e excluindo `weather_cache.xml`).
  - Atualizados `activity_main.xml`, `SourceHttpClient.kt`, `README.md`, `ROADMAP.md` e `docs/guides/ai-screenshot-review-guide.md`.

## [1.0.0] - 2026-12-31
### Released
- **Fechamento da versão `1.0.0` (`versionCode = 33`)** consolidando toda a evolução desde a `v0.8.2`:
  - Arquitetura desacoplada com camada `forecast/` isolada da apresentação (`ui/`, `widget/`).
  - Motor multi-fonte (`CPTEC/INPE` 60% + `Open-Meteo` 40% com consenso diurno `06h–17h` entre ECMWF, GFS e ICON), busca unificada deduplicada (`fetchAllSnapshots`), retry automático, hierarquia monotônica de ícones, fallback CPTEC-only seguro (`--%`) e cache resolvido offline.
  - Visual final com cards sem numeração, borda superior sobreposta (`bg_border_cutout.xml`), `Sábado`/`Domingo` sem `:`, chuva empilhada (`Manhã:` / `Tarde:`), espaçamento interno refinado, rodapé simplificado e cabeçalho ajustado para nomes longos (`São Francisco de Paula`).
  - Placeholders em `activity_main.xml`, `User-Agent` em `SourceHttpClient.kt`, `ROADMAP.md` e `docs/guides/ai-screenshot-review-guide.md` atualizados para `v1.0.0`.
- **Documentação com capturas reais (`README.md`, `docs/images/`):**
  - Adicionadas 3 capturas reais do Motorola Edge 30 (`widget-fim-de-semana.png`, `widget-proximos-6-dias.png`, `gerenciador-cidades.png`).
  - Atualizadas arquitetura de pacotes, lista de funcionalidades, contagem de testes (`30` testes unitários) e instruções de instalação via GitHub Release.
- **Tag e Release no GitHub:** tag anotada `v1.0.0` e GitHub Release `v1.0.0` com link para o APK assinado (`rota-clima-rs-v1.0.0.apk`, Run #53055463991) gerado pelo CI.

## [0.11.3] - 2026-12-31
### Changed
- **Menos espaço entre linhas, mais respiro interno nos cards e fim do truncamento em `São Francisco de Paula` (`widget_list_row.xml`, `widget_city_card.xml`, `widget_six_day_card.xml`):**
  - **Fim de Semana (`widget_list_row.xml`, `widget_city_card.xml`):**
    - Removido o padding/margem vertical externo entre linhas (`0.5dp` topo + `0.5dp` base → `0dp`) para reinvestir dentro dos cards.
    - `paddingTop` de `11.5dp` → `12.2dp`, `paddingBottom` de `6.5dp` → `7.2dp`, chuva `Manhã:`/`Tarde:` ampliada de `8.8sp` → `9.1sp` e divisória central de `48dp` → `49dp`.
    - Cabeçalho sobreposto mais compacto lateralmente (padding da barra `7dp` → `6dp`, padding de título/badge `3dp` → `2dp`, `marginStart` do badge `3dp` → `2dp` e `letterSpacing="-0.02"` no título) mantendo `11.0sp` para caber `São Francisco de Paula` sem reticências.
  - **Próximos 6 Dias (`widget_six_day_card.xml`):**
    - Padding externo de `card_root` reduzido (`1.5dp`/`1.5dp` → `0.5dp`/`0dp`).
    - `paddingTop` de `11.0dp` → `12.5dp`, `paddingBottom` de `6.5dp` → `7.5dp`, margem superior da chuva `1dp` → `1.5dp`, `lineSpacingMultiplier` de `1.02` → `1.08` (mantendo `8.2sp`) e divisórias de `56dp` → `58dp`.
  - Placeholders em `activity_main.xml`, `User-Agent` em `SourceHttpClient.kt` e `docs/guides/ai-screenshot-review-guide.md` atualizados para `v0.11.3`.

## [0.11.2] - 2026-12-31
### Changed
- **Espaçamento interno vertical refinado nos dois widgets e na prévia do app (`widget_list_row.xml`, `widget_city_card.xml`, `widget_six_day_card.xml`):**
  - Reaproveitadas as margens redundantes ao redor da linha do emoji (`-3dp` no Fim de Semana, `-2dp` nos Próximos 6 Dias) somadas a `+2.5dp`/linha da folga inferior medida na captura real da `v0.11.1` (`~32.1dp` livres).
  - **Fim de Semana (`widget_list_row.xml`, `widget_city_card.xml`):** `paddingTop` aumentado de `8.5dp` para `11.5dp` (mais ar entre o nome da cidade e `Sábado`/`Domingo`), `paddingBottom` de `4dp` para `6.5dp` (mais ar entre `Tarde:` e a borda inferior), removidas as margens `layout_marginTop="1.5dp"` redundantes nos blocos ícone+temp e chuva, e divisória central ajustada de `50dp` para `48dp`.
  - **Próximos 6 Dias (`widget_six_day_card.xml`):** `paddingTop` de `8.5dp` para `11.0dp`, `paddingBottom` de `4.5dp` para `6.5dp`, removida a margem `1dp` acima dos ícones, margem de chuva reduzida de `2dp` para `1dp`, e divisórias verticais ajustadas de `58dp` para `56dp`.
  - Placeholders em `activity_main.xml`, `User-Agent` em `SourceHttpClient.kt` e `docs/guides/ai-screenshot-review-guide.md` atualizados para `v0.11.2` (alinhando também referências antigas a `M:`/`T:` e `Sábado:`/`Domingo:` ao formato empilhado `Manhã:` / `Tarde:`).

## [0.11.1] - 2026-12-31
### Changed
- **Chuva por período empilhada (`Manhã:` / `Tarde:`) nos dois widgets e na prévia do app (`City.kt`, `widget_list_row.xml`, `widget_city_card.xml`, `widget_six_day_card.xml`, `WeatherWidgetService.kt`, `SixDayWidgetService.kt`, `MainActivity.kt`):**
  - Aproveitando o espaço vertical livre medido nas capturas reais da `v0.11.0` (~83dp no Próximos 6 Dias e ~73dp no Fim de Semana), o campo de chuva passou de 1 linha abreviada (`M: XX% | T: YY%`) para **2 linhas empilhadas por extenso**: `Manhã: XX%` e `Tarde: YY%` (ou `--%` quando sem probabilidade numérica).
  - Novo getter `DayForecast.rainPeriodLabeledStacked` (preservando `rainPeriodSingleLine`, `rainPeriodCompact` e `rainPeriodStacked`).
  - **Próximos 6 Dias:** fonte de chuva aumentada de `7.3sp` para **`8.2sp`** (`sans-serif-condensed`, `lineSpacingMultiplier="1.02"`), divisórias verticais ajustadas de `50dp` para `58dp` e padding vertical do card refinado (`8.5dp` topo / `4.5dp` base).
  - **Fim de Semana:** chuva em **`8.8sp`** (`lineSpacingMultiplier="1.05"`), divisória central ajustada de `44dp` para `50dp` e padding vertical levemente reduzido (`0.5dp` linha / `8.5dp` topo / `4dp` base) para manter as 16 cidades inteiras com folga.
  - **Rodapé simplificado (`WeatherWidgetProvider.kt`, `SixDayWidgetProvider.kt`, `widget_weather_grid.xml`):** removida a legenda redundante `Chuva M: Manhã | T: Tarde`, mantendo datas, horário e `<Fontes>`.
  - Placeholders de versão em `activity_main.xml`, `User-Agent` em `SourceHttpClient.kt` e `docs/guides/ai-screenshot-review-guide.md` atualizados para `v0.11.1`.
  - **Testes:** adicionadas asserções para `rainPeriodLabeledStacked` em `WeatherParserTest` e `ForecastMergerTest`.

## [0.11.0] - 2026-12-31
### Changed
- **Visual sem números com borda superior sobreposta e fontes maiores (`bg_border_cutout.xml`, `widget_list_row.xml`, `widget_city_card.xml`, `widget_six_day_card.xml`):**
  - Removidos os prefixos numéricos (`1.`, `2.`...) dos cards nos widgets e na prévia do app (`city.name`), mantendo `city.number` internamente e na tela `CitiesActivity`.
  - Título da cidade e badge de temperatura agora ficam **sobrepostos à borda superior** via `FrameLayout` + recorte em 2 tons (`#0B1018` / `#111824`), deixando a linha colorida visível entre os dois textos e liberando espaço vertical útil sem truncar `São Francisco de Paula` ou `São José dos Ausentes`.
  - Fontes e ícones ampliados: Fim de Semana (`11.0sp` título, `9.6sp` badge, `9.6sp` dia, `17.5sp` emoji, `11.5sp` temp, `9.0sp` chuva) e Próximos 6 Dias — **Opção A em 1 linha** (`11.8sp` título, `10.4sp` badge, `9.8sp` dia, `18sp` emoji, `9.6sp` temp, `7.3sp` `M: XX% | T: YY%`).
  - Removido `:` após `Sábado`, `Domingo` e `Domingo (Hoje)` nos widgets e na prévia.
  - Placeholders de versão em `activity_main.xml` e `User-Agent` em `SourceHttpClient.kt` atualizados para `v0.11.0`, e guia `docs/guides/ai-screenshot-review-guide.md` revisado.

### Fixed
- **Fallback CPTEC-only e busca em lote deduplicada (`City.kt`, `ForecastMerger.kt`, `SnapshotCacheCodec.kt`, `OpenMeteoSource.kt`, `ForecastAggregator.kt`, `WeatherRepository.kt`, `WeatherWorker.kt`):**
  - Adicionado `hasRainProbability` em `DayForecast` (persistido em `SnapshotCacheCodec`): quando nenhuma fonte retorna probabilidade numérica de chuva (ex.: apenas `CPTEC`), o app preserva o ícone original da fonte (`🌧️`/`🌦️`/`⛈️`) e exibe `M: --% | T: --%` em vez de fabricar `M: 0% | T: 0%` e rebaixar para `🌤️`.
  - `WeatherWorker` agora usa `WeatherRepository.fetchAndCacheAll` → `ForecastAggregator.fetchAllSnapshots`, consultando cada fonte **uma única vez** com as cidades dos dois widgets deduplicadas por `cptecId` (evita rate-limit e garante sincronia exata entre widgets).
  - `OpenMeteoSource` ganhou retry automático (`maxAttempts = 2`, `retryDelayMs = 450L`) e suporte a resposta `JSONObject` para lista com 1 única cidade.
- **Testes:** +4 novos testes em `ForecastMergerTest` cobrindo fallback sem chuva numérica, round-trip de `hasRainProbability`, deduplicação de `fetchAllSnapshots`, payload de 1 cidade e retry na `OpenMeteoSource`.

## [0.10.1] - 2026-12-31
### Fixed
- **Hierarquia monotônica de severidade e consenso diurno multi-modelo (`ForecastMerger` + `OpenMeteoSource`):**
  - `OpenMeteoSource` agora solicita `weather_code` horário (`06h–17h`) e calcula a **mediana de severidade entre ECMWF, GFS e ICON**, impedindo que trovoadas noturnas (`18h–05h`) ou um único modelo outlier classifiquem o período diurno como `STORM` (`⛈️`).
  - `ForecastMerger.resolveCondition` restringe `⛈️` (`STORM`) a `≥ 75%` de risco diurno; a faixa `45%–74%` exibe sempre `🌦️` (`SHOWERS`), impedindo que um dia de `74%` apareça mais severo (`⛈️`) que um dia de `76%`–`91%` (`🌧️`).
- **Exibição de sol pleno (`☀️`) em dias secos (`CptecSource`, `CptecParser`, `ForecastMerger`):**
  - Sigla `"ps"` (*predomínio de sol*) do CPTEC mapeada para `CLEAR` (`☀️`) ao lado de `"cl"`.
  - Dias com risco diurno residual (`≤ 10%`, ex.: `M: 4% | T: 6%`) e sinal de céu aberto em qualquer fonte ativa promovem `PARTLY_CLOUDY` para `CLEAR` (`☀️`), preservando `☁️`/`🌫️`.
- **Isolamento do rótulo de fontes e clique nos cards dos widgets (`WeatherWidgetProvider`, `SixDayWidgetProvider`, `MainActivity`):**
  - Removido `compactSources` dos `AppWidgetProvider` e o default hardcoded `"Open-Meteo"` dos snapshots: o rodapé exibe diretamente o `sourcesLabel` resolvido pelo `ForecastAggregator` (e omite o sufixo quando o cache está vazio).
  - Registrado `setPendingIntentTemplate` nos dois widgets para abrir a `MainActivity` diretamente na aba correspondente (`Fim de Semana` ou `Próximos 6 Dias`) ao tocar em um card.
- **Fim de truncamento e padronização visual entre os dois widgets:**
  - **Fim de Semana (`widget_list_row.xml`, `widget_city_card.xml`):** cabeçalho em `sans-serif-condensed` (`11.0sp` bold + padding horizontal `6dp`), eliminando reticências em nomes longos como `4. São Francisco de Paula` e `16. São José dos Ausentes`.
  - **Próximos 6 Dias (`widget_six_day_card.xml`, `SixDayWidgetService`, `MainActivity`):** unificados o formato `M: XX% | T: YY%` (`7.3sp` `sans-serif-condensed` com `1.5dp` de folga lateral junto às divisórias) e a unidade `min°-max°C` (`9.3sp` `sans-serif-condensed`).

## [0.10.0] - 2026-12-31
### Changed
- **Separação completa entre camada de previsão/merge e camada de apresentação (`forecast/`):**
  - Novos contratos agnósticos de provedor em `forecast/ForecastSource.kt` (`WeatherCondition`, `SourceDayForecast`, `ForecastSource`, `WeightedSourceDay`), permitindo adicionar, remover ou reponderar fontes sem tocar na interface.
  - **`forecast/ForecastMerger.kt`:** fonte única de verdade para merge ponderado, resolução determinística de conflitos de ícone, classificação de `AlertLevel` e formatação de badges. `WeatherParser.reconcileEmojiWithRain` passa a delegar para ele.
  - **`forecast/sources/OpenMeteoSource.kt`** e **`CptecSource.kt`** (com **`SourceHttpClient.kt`**): implementações plugáveis de Open-Meteo (ECMWF/GFS/ICON) e CPTEC/INPE isoladas da UI e do repositório.
  - **`forecast/ForecastAggregator.kt`:** orquestra 1..N fontes, tolera falha parcial de fontes individuais e entrega snapshots já prontos para exibição (`sourcesLabel` dinâmico).
  - **`forecast/SnapshotCacheCodec.kt` + `WeatherRepository.kt`:** o cache agora salva o snapshot *já resolvido* (independente de JSON da Open-Meteo ou XML do CPTEC), com fallback de leitura única para caches anteriores à `v0.10.0`.
  - **`MainActivity`, `WeatherWidgetService` e `SixDayWidgetService`:** removidos todos os imports/chamadas a `WeatherParser`; a apresentação apenas lê e exibe os dados prontos.
- **Legibilidade dos 6 Dias (`widget_six_day_card.xml`):** fonte de `M:XX% | T:YY%` ajustada de `8.5sp` para **`8.0sp`** (`sans-serif-condensed`) para dar respiro lateral em relação aos divisores verticais.
- Placeholders de versão em `activity_main.xml` atualizados para `v0.10.0`.

### Fixed
- **Contradição de ícones na faixa `30%–59%` de chuva (`ForecastMerger.resolveCondition`):** regra agora 100% determinística pelo pico diurno (`max(M, T)`): `< 45%` nunca exibe ícone de chuva (`🌤️`/`☀️`/`☁️`/`🌫️`); `45%–74%` exibe `🌦️` (ou `⛈️` se houver sinal de trovoada com chuva `≥ 60%`); `≥ 75%` exibe `🌧️` (ou `⛈️`). Elimina casos como `Nova Petrópolis Dom 03` (`53%` com `🌤️`) vs. `São Francisco de Paula Dom 03` (`53%` com `🌦️`).
- Novos testes em `ForecastMergerTest` cobrindo resolução determinística, merge com 3 fontes plugáveis tolerando falha parcial e round-trip de `SnapshotCacheCodec`.

## [0.9.3] - 2026-12-31
### Changed
- **Remoção do emoji `💧` para ampliar os textos M/T nos dois widgets e prévias no app:**
  - Adicionado token semântico `@color/rain_text` (`#FFBAE6FD`, azul-gelo de alto contraste sobre `#111824`) em `res/values/colors.xml` para identificar visualmente a chuva sem depender do emoji.
  - **Próximos 6 Dias (`widget_six_day_card.xml`, `DayForecast.rainPeriodCompact`, `SixDayWidgetService`):** formato `M:XX% | T:YY%` com `sans-serif-condensed`, `includeFontPadding="false"`, padding lateral do card reduzido (`5dp → 3dp`, mantendo o header em `8dp`) e fonte ampliada de `6.4sp` para **`8.5sp`**.
  - **Fim de Semana (`widget_list_row.xml`, `widget_city_card.xml`, `DayForecast.rainPeriodSingleLine`, `WeatherWidgetService`):** formato `M: XX% | T: YY%` com `includeFontPadding="false"` e fonte ampliada de `7.8sp` para **`8.8sp`**.
  - **Legenda no rodapé e ajuda:** substituído `💧 M: Manhã | T: Tarde` por **`Chuva M: Manhã | T: Tarde`** em `WeatherWidgetProvider`, `SixDayWidgetProvider` e `widget_weather_grid.xml`, e atualizado o diálogo de ajuda em `MainActivity`.
  - Atualizados placeholders antigos `"v0.8.0"` para `"v0.9.3"` e adicionado `clipToPadding="false"` / `paddingBottom="4dp"` no `ScrollView` de prévia em `activity_main.xml`.
- **Cabeçalho da tela de cidades (`CitiesActivity`):**
  - Botão voltar (`btn_back_cities`, `48×48dp`) alterado para `<ImageButton>` com ícone vetorial M3 `ic_arrow_back.xml` (`autoMirrored="true"`) e fundo `bg_refresh_btn` para melhor visibilidade e contraste.
  - Subtítulo encurtado para `"Lista deste widget • arraste ☰"` (`12sp`, `maxLines="2"`) e título com `16.5sp` / `maxLines="1"` / `ellipsize="end"` para evitar quebra órfã em duas linhas.

## [0.9.2] - 2026-12-31
### Fixed
- **Reconciliação bidirecional entre ícone e chuva diurna (`WeatherParser.reconcileEmojiWithRain` + `CptecParser`):**
  - Corrigida a contradição inversa em que dias com baixa chuva diurna (ex.: Porto Alegre `M: 4% | T: 25%`, Gravataí `5%/27%`, Butiá `2%/19%`) exibiam nuvem de chuva forte **`🌧️`** devido à chuva noturna (`18h–23h`/`00h–05h`) no código diário 24h ou em siglas noturnas do CPTEC (`cn`, `pcn`, `pnn`).
  - Regras agora 100% bidirecionais pelo pico diurno (`max(M, T)`): `< 30%` nunca exibe ícone de chuva (`🌤️`); `30%–59%` suaviza chuva forte (`🌧️`/`⛈️`) para pancadas (`🌦️`); `60%–74%` usa `🌦️`; `≥ 75%` usa `🌧️` (ou `⛈️`).
  - Novo teste unitário cobrindo todas as faixas de reconciliação bidirecional em `WeatherParserTest`.

### Changed
- **Legibilidade dos percentuais M/T e ergonomia do rodapé (`android-ux-material3`):**
  - **Próximos 6 Dias:** formato compacto **`💧M:XX%|T:YY%`** (`DayForecast.rainPeriodCompact`) permitindo subir a fonte de `5.6sp` para **`6.4sp`** (+14% mais legível) sem quebra de linha.
  - **Fim de Semana:** fonte do `💧 M: XX% | T: YY%` ampliada de `7.2sp` para **`7.8sp`** dentro das células centralizadas.
  - Botão de atualização **`↻`** no rodapé ampliado de `28dp` para **`32dp`** sem aumentar a altura da barra.

## [0.9.1] - 2026-12-31
### Changed
- **Fim de Semana (`widget_list_row.xml` / `widget_city_card.xml`):** conteúdo de cada célula (`Sábado:` / `Domingo:`, ícone + temperatura e `💧 M: XX% | T: YY%`) centralizado horizontalmente dentro da célula.
- **Próximos 6 Dias (`widget_six_day_card.xml` / `SixDayWidgetService` / `MainActivity`):** unificado para o mesmo formato em **linha única** **`💧 M: XX% | T: YY%`** com fonte reduzida (`5.6sp`) e padding lateral compacto (`5dp`), eliminando a quebra de linha e mantendo as 7 cidades sem rolagem.

## [0.9.0] - 2026-12-31
### Added
- **Chance de chuva separada por período (Manhã vs. Tarde) nos dois widgets e prévias:**
  - `WeatherParser.buildOpenMeteoUrl` passa a solicitar `hourly=precipitation_probability` na mesma chamada em lote, calculando o pico médio multi-modelo (ECMWF, GFS e ICON) separado para **Manhã (`06h–12h`)** e **Tarde (`12h–18h`)**.
  - **Fim de Semana:** exibe **`💧 M: XX% | T: YY%`** em linha dedicada abaixo do ícone e temperatura (eliminando a divergência `"chuva"` vs `"chance"` e mantendo as 16 cidades sem rolagem).
  - **Próximos 6 Dias:** exibe **`💧 M: XX%`** e **`T: YY%`** empilhados em 2 linhas em cada coluna diária (mantendo as 7 cidades sem rolagem).
  - **Legenda no rodapé:** incluído **`💧 M: Manhã | T: Tarde`** na barra inferior de ambos os widgets (`WeatherWidgetProvider`, `SixDayWidgetProvider`, `widget_weather_grid.xml`) e no diálogo de ajuda (`MainActivity`).
- **Ícone sincronizado ao período diurno (`06h–18h`):** a reconciliação `reconcileEmojiWithRain` usa `max(Manhã, Tarde)` quando há dados horários, evitando que chuva de madrugada (`00h–05h`) distorça o ícone de um dia seco.
- Novo teste unitário em `WeatherParserTest` validando extração horária multi-modelo (Manhã/Tarde), exclusão de chuva de madrugada e formatação `rainPeriodSingleLine` / `rainPeriodStacked`.

## [0.8.3] - 2026-12-31
### Fixed
- **Coerência entre ícone do tempo e `% de chuva` (`WeatherParser.reconcileEmojiWithRain`):** corrigida a contradição em que dias com alta chance de chuva (ex.: `85%`, `95%`, `98%`) podiam exibir ícone ensolarado (`🌤️` ou `🌦️` com gotinhas quase invisíveis em tamanho pequeno) quando o código do CPTEC divergia da Open-Meteo. Agora:
  - **`≥ 75%` de chuva** sempre promove o ícone para **`🌧️`** (ou **`⛈️`** em caso de trovoada).
  - **`60%–74%`** com ícone seco (`☀️`/`🌤️`/`☁️`) promove para **`🌦️`**.
- Adicionado teste unitário cobrindo a reconciliação em `WeatherParserTest`.

## [0.8.2] - 2026-12-31
### Fixed
- **Prévias do menu de widgets preenchidas até a legenda:** adicionada a **4ª linha** em `preview_widget_weekend.xml` (8 cidades: até `7. Caxias do Sul` / `8. Nova Petrópolis`) e a **4ª cidade** em `preview_widget_six_day.xml` (`4. Canela`), com espaçamento ajustado para fechar completamente o espaço restante acima da legenda.

## [0.8.1] - 2026-12-31
### Fixed
- **Prévias do menu de widgets sem cards esticados:** substituído `layout_height="0dp" layout_weight="1"` por **`layout_height="wrap_content"`** em cada card de `preview_widget_weekend.xml` (3 linhas / 6 cidades) e `preview_widget_six_day.xml` (3 cidades), mantendo a altura justa ao conteúdo exatamente como a barra da legenda e eliminando o espaço vazio interno dentro dos cards.

## [0.8.0] - 2026-12-31
### Added
- **Nome de arquivo do APK com versão no CI:** o artefato gerado pelo GitHub Actions agora sai como **`rota-clima-rs-v0.8.0.apk`** (lendo `versionName` automaticamente de `app/build.gradle.kts`).
- **Versão visível no app:** exibida no topo (`Rota Clima RS` + badge **`v0.8.0`**) e no rodapé do gerenciador (`MainActivity`).
- **Intervalo de atualização automática configurável (`WeatherWorker` + `MainActivity`):** botão **`Auto: 1 hora ▾`** no rodapé permite ver e alterar o intervalo entre **`15 minutos`**, **`30 minutos`**, **`1 hora (padrão)`**, **`2 horas`**, **`6 horas`** ou **`Somente manual`**.

### Changed
- **Menu de widgets ainda mais compacto (`4 × 2`):**
  - Títulos limpos sem repetição (**`Fim de Semana`** e **`Próximos 6 Dias`**) para o subtítulo do grupo aparecer completo (`Fim de Semana, Próximos 6 Dias`) sem reticências.
  - Descrições em 1 linha (`2 cidades/linha • até 16 sem rolar` e `1 cidade/linha • 6 dias • até 7 sem rolar`).
  - Prévias ajustadas para **2 linhas** (4 cards em Fim de Semana, 2 cidades em 6 Dias) em formato **`4 × 2`** (redimensionável livremente até tela cheia na tela inicial).
  - `updatePeriodMillis="0"` nos providers para que o intervalo escolhido pelo usuário no `WeatherWorker` seja a única fonte de agendamento.
- **Toolchain & CI na linha 9:** Gradle **`9.9.4`** com Wrapper (`./gradlew`) + **AGP `9.5.3`** (Kotlin integrado), **0 avisos** no GitHub Actions.

## [0.7.4] - 2026-12-30
### Changed
- **Prévias do seletor de widgets redesenhadas em formato compacto `4 × 3` (redimensionável até tela cheia):**
  - `weather_widget_info.xml` e `six_day_widget_info.xml`: `targetCellHeight="3"`, `minHeight="240dp"`, `minResizeHeight="180dp"` (mantendo `resizeMode="horizontal|vertical"` para esticar à vontade na tela inicial).
  - `preview_widget_weekend.xml` (3 linhas / 6 cidades) e `preview_widget_six_day.xml` (3 cidades): layout fiel ao widget real — ícones grandes, colunas `Sábado:`/`Domingo:` e 6 dias com divisores verticais, `% chuva` e bolinhas coloridas na legenda — eliminando totalmente o espaço preto vazio dentro dos cards.

## [0.7.3] - 2026-12-30
### Fixed
- **Prévias do seletor de widgets mais proporcionais:** `preview_widget_weekend.xml` (6 linhas / 12 cidades) e `preview_widget_six_day.xml` (6 cidades) agora preenchem os cards de forma compacta, eliminando o excesso de espaço preto interno visto na `v0.7.2`.
- **Descrições sem corte (`...`):** encurtadas em `strings.xml` (`2 cidades/linha (até 16 sem rolar) • CPTEC + Open-Meteo.` / `1 cidade/linha, 6 dias (até 7 sem rolar) • CPTEC + Open-Meteo.`).

## [0.7.2] - 2026-12-30
### Added
- **Prévias reais no seletor de widgets do Android (`android:previewLayout`):**
  - `preview_widget_weekend.xml` e `preview_widget_six_day.xml` substituem a grade branca vazia com ícone no meio por prévias escuras realistas (cards verdes/amarelos/vermelhos, temperaturas, ícones, legenda e botão `↻`).
- **Ícone adaptativo (`mipmap-anydpi-v26`):** `ic_launcher.xml` e `ic_launcher_round.xml` com fundo AMOLED (`#0B1018`) e sol/nuvem centralizados na safe zone — elimina a borda branca ao redor do ícone no launcher e no seletor de widgets.

### Fixed
- **Descrições dos widgets em `strings.xml`:** corrigida a referência antiga `"Grade 2x7"` para `"2 cidades por linha... (até 16 visíveis sem rolar)"` e padronizada a descrição do widget de 6 dias (`até 7 visíveis sem rolar`).

## [0.7.1] - 2026-12-30
### Fixed
- **Widget Fim de Semana (borda inferior da 8ª linha):** ajuste fino de `-1.5dp` por linha (`row 2dp → 1.5dp`, `marginTop 6dp → 5.5dp`, mantendo `card 7dp`) para exibir a borda arredondada inferior de `15. Butiá` / `16. Canela` inteira, sem vão sobrando nem corte atrás da legenda.

## [0.7.0] - 2026-12-30
### Added
- **Skill `android-ux-material3`** adicionada em `.agents/skills/android-ux-material3/`.
- **Tokens semânticos em `res/values/colors.xml`** (hierarquia dark M3: `surface`, `surface_container*`, `primary`, `action_positive`, `on_surface*`, `error*`, `info*`).
- **Edge-to-Edge + `WindowInsets` (`systemBars`, `displayCutout` e `ime`)** em `MainActivity` e `CitiesActivity` (compatível com Android 15 / API 35, sem atributos obsoletos no tema base).
- **Botão voltar (`←`)** `48×48 dp` no topo esquerdo de `CitiesActivity`.
- **Feedback visual de carregamento e erro/offline:** `ProgressBar` linear horizontal em `MainActivity` e na busca de cidades; barra não-bloqueante **`Sem conexão • exibindo previsão de HH:mm`** com botão **`Tentar novamente`**.

### Changed
- **Ergonomia (alvos `≥ 48 dp` e escala de fonte):** botões, abas, campo de busca, `☰` (arrastar) e `✕` (remover) atualizados para `minHeight="48dp"` / `48×48 dp` com `layout_height="wrap_content"` e margens laterais de `16 dp` (grade M3 Compact).
- **Acessibilidade (WCAG 2.2 AA & TalkBack):** `contentDescription` em `btn_help` (`"Ajuda"`), `btn_back_cities` (`"Voltar"`) e `btn_widget_refresh` (`"Atualizar previsão"`); `accessibilityLiveRegion="polite"` em `tv_status`, `tv_search_status` e `tv_undo_message`; contraste secundário elevado (`#64748B → #94A3B8`).
- **Widgets `RemoteViews` preservados:** nenhum ajuste de altura feito nos cards calibrados (`widget_list_row.xml` / `widget_six_day_card.xml`).

## [0.6.2] - 2026-12-30
### Changed
- **Navegação sem confusão entre listas (`MainActivity` → `CitiesActivity`):**
  - Removidas as abas duplicadas (`Fim de Semana` / `Próximos 6 Dias`) de dentro da tela de edição de cidades.
  - A aba escolhida na tela principal agora define **estritamente** o escopo de tudo abaixo dela — exibido em destaque (**`Gerenciando: Fim de Semana`** ou **`Gerenciando: Próximos 6 Dias`**).
  - Ao tocar em **`Editar cidades`**, abre exclusivamente a lista selecionada (**`Cidades — Fim de Semana`** ou **`Cidades — Próximos 6 Dias`**). Para editar a outra lista, basta voltar e trocar a aba na tela principal.

### Fixed
- **Widget Fim de Semana:** espaçamento vertical das 8 linhas aumentado levemente (`row 1.5dp → 2dp`, `card 6.5dp → 7dp`, `marginTop 5.5dp → 6dp`, +20dp no total) para fechar o espaço vazio acima da barra de legenda sem cortar a 8ª linha.

## [0.6.1] - 2026-12-30
### Added
- **Reordenar arrastando (`RecyclerView` + `ItemTouchHelper`):** na tela `Editar Cidades`, segure/arraste o ícone **`☰`** para mover cidades de lugar instantaneamente (sem precisar tocar em `↑`/`↓` dezenas de vezes).
- **Barra de `Desfazer` (Undo):** ao remover uma cidade tocando no `✕`, aparece opção para restaurá-la imediatamente.
- **Divisor visual de dobra do widget:** linha discreta **`↑ Visíveis sem rolar no widget • ↓ Aparecem ao rolar`** após a cidade #16 (*Fim de Semana*) ou #7 (*Próximos 6 Dias*).

### Fixed
- **Widget Fim de Semana:** margem acima da legenda reduzida (`4dp → 2dp`) e cards ajustados (`6.5dp` / linha `1.5dp`) para exibir a 8ª linha (`15. Butiá` / `16. Canela`) inteira sem cortar a borda inferior.

## [0.6.0] - 2026-12-30
### Changed
- **Usabilidade de gerenciamento (`MainActivity`):**
  - Cabeçalho limpo sem jargão técnico (`Atualizado DD/MM às HH:mm • datas`) + botão **`?`** com guia rápido (cores, fontes `CPTEC/INPE 60% + Open-Meteo 40%`, listas independentes e atualização).
  - Painel de ações claro abaixo das abas com contagem e capacidade (`16 cabem sem rolar` / `7 cabem sem rolar`) e botões autoexplicativos: **`Editar cidades`**, **`Atualizar`** e **`+ Na tela inicial`**.
- **Usabilidade de cidades (`CitiesActivity`):**
  - Removidos jargões e códigos internos (`Cidades (CPTEC)` → **`Editar Cidades`**, sem `CPTEC ID` nos cards).
  - Abas com os mesmos nomes da tela principal (`Fim de Semana` / `Próximos 6 Dias`).
  - Botões claros: **`Adicionar`** / **`Na lista`**, **`Fechar busca`**, **`Concluir`** (com aviso de salvamento automático) e **`Restaurar padrão`** com diálogo de confirmação.
- **Widget Fim de Semana:** ajuste fino final para fechar o pequeno espaço vazio abaixo da 8ª linha (16 cidades inteiras).

## [0.5.2] - 2026-12-30
### Added
- **Botão discreto de atualização (`↻`) no canto inferior direito** da barra da legenda em ambos os widgets.
- **Feedback visual imediato no próprio widget:** ao tocar em `↻`, o botão muda para `…` e o rodapé exibe **`"Atualizando previsão..."`**; ao concluir, volta para `↻` e mostra o **horário exato da última atualização (`HH:mm`)**.

### Fixed
- **Ajuste fino de altura (ponto exato):**
  - Widget Fim de Semana: **16 cidades (8 linhas)** inteiras sem cortar a 8ª linha.
  - Widget Próximos 6 Dias: **7 cidades** inteiras sem cortar a 7ª cidade.

## [0.5.1] - 2026-12-30
### Fixed
- **Isolamento estrito entre `Lista FDS` e `Lista 6 Dias`:** corrigida condição de corrida assíncrona em `CitiesActivity.addCityFromMatch` (captura `targetList` antes da geocodificação) e adicionada validação de assinatura de cidades no cache em `WeatherRepository` para impedir previsões deslocadas entre listas.
- `MainActivity.onResume` agora dispara atualização de ambos os widgets sempre que qualquer uma das listas for alterada.
- **Encaixe exato no Motorola Edge 30:** altura/margens ajustadas para exibir **exatamente 16 cidades (8 linhas)** no widget de Fim de Semana e **exatamente 7 cidades** no widget de Próximos 6 Dias, sem pedaço da próxima cidade aparecendo.
- Removido aviso menor do compilador em `WeatherParser.shortDayLabelPtBr`.

## [0.5.0] - 2026-12-30
### Added
- **Segundo widget nativo — `Clima RS — Próximos 6 Dias` (`SixDayWidgetProvider` + `SixDayWidgetService`):** 1 cidade por linha com **6 dias consecutivos a partir de hoje**, temperaturas lado a lado (`21°-26°`), ícone, `% chuva`, bordas dinâmicas verde/amarelo/vermelho, rolagem vertical (`ListView`) e toque para atualizar.
- **Duas listas de cidades completamente independentes (`CityStore` + `WidgetListType`):**
  - **`Lista FDS`** (preserva as cidades já salvas da `v0.4.1`).
  - **`Lista 6 Dias`** (armazenamento, busca, ordenação e cache próprios).
- **Abas em `MainActivity` e `CitiesActivity`:** alternância rápida entre **`Fim de Semana`** e **`Próximos 6 Dias`**, com botões **Cidades**, **Atualizar** e **Fixar** atuando sobre a lista/widget selecionado.
- **Sincronização dupla no `WeatherWorker`** e caches independentes em `WeatherRepository`.
- Testes unitários para `parseMultiDayBatchResponse` e `extractMultiDayRangeLabel`.

## [0.4.1] - 2026-12-30
### Added
- **Modo domingo (hoje):** quando o dia atual no fuso `America/Sao_Paulo` for **domingo**, o widget e o app exibem **somente a previsão de domingo (`Domingo (Hoje):`)**, sem pular para o próximo fim de semana.
- Legenda exibe **`Dom dd/MM (Hoje)`** e o cabeçalho do card exibe apenas a máxima do dia (ex.: `28°C` ou `<25°C`).
- Teste unitário cobrindo o modo domingo em `WeatherParserTest`.

## [0.4.0] - 2026-12-30
### Fixed
- **Widget rolável (`ListView` + `WeatherWidgetService`):** suporta qualquer quantidade de cidades (14, 17, 21+) sem cortar ícones, temperaturas ou `% chuva`.
- **Card ímpar alinhado:** última cidade sozinha na linha agora mantém a largura de 1 coluna (tanto no widget quanto no app).
- **Busca de cidades (`CitiesActivity`):** ao adicionar uma cidade, a lista de resultados fecha automaticamente e o teclado recolhe; adicionado botão **Limpar** e suporte à lupa do teclado (`IME_ACTION_SEARCH`); cidades já adicionadas já aparecem como **`✓` desabilitado** (botão alargado para `52dp`).
- **Status do app:** `tv_status` agora suporta 2 linhas sem cortar `40%`.

### Changed
- Lista padrão: **`Porto Alegre (Origem)`** alterado para **`Porto Alegre`**.

## [0.3.0] - 2026-12-30
### Added
- **Seleção e gerenciamento de cidades (CPTEC):** nova tela `CitiesActivity` (botão **Cidades** no app) permitindo buscar qualquer município brasileiro disponível no **CPTEC/INPE** (`listaCidades`), resolver coordenadas automaticamente via Open-Meteo Geocoding, **adicionar**, **remover**, **reordenar (↑/↓)** e **restaurar padrão (14 RS)**.
- Persistência das cidades escolhidas em `CityStore` (`SharedPreferences`), compartilhada entre `MainActivity`, `WeatherRepository`, `WeatherWorker` e `WeatherWidgetProvider`.
- **Assinatura persistente configurada no GitHub Actions:** secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD` cadastrados no repositório para permitir atualizações por cima sem desinstalar a partir da `v0.3.0`.
- Testes unitários para busca/normalização de cidades do CPTEC em `CptecParserTest`.

### Changed
- Cidade #2 renomeada de **`Morungava (Gravataí)`** para **`Gravataí`** (coordenadas exatas do centro).
- Fonte do nome das cidades ampliada para **`11.6sp` branco puro em negrito**.

## [0.2.1] - 2026-12-30
### Changed
- Espaçamento horizontal ampliado dentro e entre os cards (`8dp` padding lateral, `2.5dp` margem horizontal, `5dp` padding externo), equilíbrio vertical ajustado e **nomes das cidades maiores** (`10.8sp`).
- Toque no widget agora exibe confirmação rápida (`Toast`: `"Atualizando previsão..."`).
- **AGP atualizado para `8.6.1`** (suporte nativo a `compileSdk = 35`, sem aviso de compatibilidade).
- **CI atualizado para versões LTS/Node 24:** `JDK 21` (Temurin), `actions/checkout@v6`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6` e `actions/upload-artifact@v7` (`archive: false` para download direto do `.apk` sem `.zip`).

## [0.2.0] - 2026-12-30
### Added
- **Multi-fonte ponderada:** **CPTEC/INPE** (`servicos.cptec.inpe.br/XML/cidade/7dias/{id}/previsao.xml`) como fonte **principal (peso 60%)** para todas as 14 cidades do RS + consenso **Open-Meteo multi-modelo (`ECMWF`, `GFS`, `ICON`)** como fonte **auxiliar (peso 40%)** para ajuste fino de temperatura e `%` de chuva.
- Fallback automático para Open-Meteo multi-modelo caso o CPTEC esteja indisponível ou sem a data desejada.
- `CptecParser` e testes unitários (`CptecParserTest` + testes de ponderação e média multi-modelo em `WeatherParserTest`).
- Suporte a assinatura persistente opcional via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) para permitir atualizar o APK por cima sem desinstalar.

### Changed
- Espaçamento interno e externo otimizados (`3dp` root, `1dp` card margin), ícones ampliados (`21sp`), temperaturas em destaque (`12sp` branco puro) e legenda inferior exibindo fontes ativas (`CPTEC 60% + ECMWF/GFS/ICON 40%`).

## [0.1.1] - 2026-12-30
### Changed
- Cards da grade 2×7 agora preenchem a altura da linha (`match_parent`) eliminando os espaços vazios verticais no Motorola Edge 30.
- Fontes e ícones ampliados para melhor leitura; `tv_city_name` ajustado para evitar corte em nomes longos (`9. São Francisco de Paula`).
- Legenda inferior agora exibe discretamente as datas da previsão (`Sáb dd/MM • Dom dd/MM • Open-Meteo`).

## [0.1.0] - 2026-12-30
### Added
- Estrutura Android nativa (`app/`): Kotlin 1.9.24, Gradle 8.8, AGP 8.5.2, `minSdk 26`, `targetSdk 35`.
- `WeatherParser` com resolução automática de sábado/domingo, classificação de faixa térmica e mapeamento de códigos WMO.
- `WeatherRepository` com requisição única em lote à Open-Meteo e cache local.
- `WeatherWorker` (`WorkManager`) para sincronização periódica e sob demanda.
- `WeatherWidgetProvider` (`AppWidgetProvider` + `RemoteViews`) renderizando grade 2 × 7 com bordas dinâmicas verde/amarelo/vermelho e toque para atualizar.
- `MainActivity` com prévia ao vivo e botão **Fixar Widget**.
- Testes unitários JUnit (`WeatherParserTest`) e workflow CI (`.github/workflows/android-apk.yml`).
