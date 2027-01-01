# Rota Clima RS (`widget-weather-mobile`)

[![Android APK Build](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml/badge.svg)](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/pitinga/widget-weather-mobile?label=release)](https://github.com/pitinga/widget-weather-mobile/releases/latest)
[![Android API](https://img.shields.io/badge/Android-API%2026%E2%80%9336-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Gradle](https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle&logoColor=white)](https://gradle.org/)

Aplicativo Android nativo (**Kotlin** + `AppWidgetProvider` + `RemoteViewsService` + `WorkManager`) com **dois widgets de previsão do tempo independentes e roláveis**, sem depender de KWGT ou chaves de API pagas.

Otimizado para telas AMOLED 20:9 (**Motorola Edge 30**, `1080 × 2400`) e totalmente redimensionável (`horizontal|vertical`).

---

## Capturas reais (Motorola Edge 30)

<table>
  <tr>
    <th align="center">Widget — Fim de Semana</th>
    <th align="center">Widget — Próximos 6 Dias</th>
    <th align="center">Gerenciador de Cidades</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/widget-fim-de-semana.png" width="250" alt="Widget Fim de Semana no Motorola Edge 30 com 16 cidades, borda superior sobreposta e Manhã/Tarde empilhados" /></td>
    <td align="center"><img src="docs/images/widget-proximos-6-dias.png" width="250" alt="Widget Próximos 6 Dias no Motorola Edge 30 com 7 cidades e 6 dias consecutivos" /></td>
    <td align="center"><img src="docs/images/gerenciador-cidades.png" width="250" alt="Tela de gerenciamento de cidades com busca no CPTEC e reordenação por arraste" /></td>
  </tr>
</table>

> *Nota:* a captura do widget **Próximos 6 Dias** acima foi tirada na série `v0.11.x` antes do empilhamento da chuva; a partir da **`v1.0.0`**, os dois widgets exibem `Manhã: XX%` e `Tarde: YY%` empilhados e o ajuste lateral do cabeçalho para nomes longos como `São Francisco de Paula`.

---

## Principais funcionalidades (`v1.0.1`)

### 1. Dois widgets nativos independentes com rolagem
| Widget | Layout | Capacidade visível sem rolar | Destaque |
| :--- | :--- | :--- | :--- |
| **Fim de Semana** | 2 cidades por linha | Até **16 cidades** (8 linhas) | Exibe `Sábado` e `Domingo` (sem `:`); aos domingos mostra somente **`Domingo (Hoje)`** |
| **Próximos 6 Dias** | 1 cidade por linha | Até **7 cidades** | 6 dias consecutivos a partir de hoje com ícone, `min°–max°C` e chuva por período |

- **Cards com borda superior sobreposta (sem numeração):** título da cidade e faixa de temperatura ficam posicionados sobre a linha superior da borda colorida, liberando área útil para fontes e ícones maiores.
- **Chuva por período empilhada (`Manhã:` / `Tarde:`):** exibição por extenso em duas linhas (`Manhã: XX%` e `Tarde: YY%`, ou `--%` quando a fonte não informa probabilidade numérica), dispensando abreviações no rodapé.
- **Bordas dinâmicas por temperatura máxima do período:**
  - Verde: **Ideal** (`< 25°C`)
  - Amarelo: **Atenção** (`25°C` a `30°C`)
  - Vermelho: **Quente** (`> 30°C`)
- **Toque no card e atualização rápida:** tocar em qualquer card abre o app diretamente na aba correspondente (`Fim de Semana` ou `Próximos 6 Dias`). O botão **`↻`** no canto inferior direito mostra feedback imediato (`…` + `"Atualizando previsão..."`) e atualiza o rodapé limpo (`datas • HH:mm • <Fontes>`).
- **Prévias compactas `4 × 2`** no seletor de widgets do Android (redimensionáveis até tela cheia) e **ícone adaptativo AMOLED** sem borda branca.

### 2. Camada de previsão multi-fonte desacoplada (sem API key)
- **Fonte principal (60%):** [CPTEC/INPE](https://servicos.cptec.inpe.br/) (`previsao.xml` de 7 dias, consultado em paralelo; inclui mapeamento de `"ps"` → `☀️`).
- **Fonte auxiliar (40%):** [Open-Meteo](https://open-meteo.com/) em chamada em lote com retry automático combinando **ECMWF (`ecmwf_ifs025`)**, **GFS (`gfs_seamless`)** e **ICON (`icon_seamless`)** com consenso diurno (`06h–17h`) por mediana de severidade.
- **Busca unificada e deduplicada (`fetchAllSnapshots`):** cada fonte é consultada uma única vez com a união das cidades dos dois widgets (por `cptecId`), mantendo os widgets sincronizados e reduzindo requisições.
- **Resolução determinística e fallback seguro:** hierarquia monotônica de ícones (`⛈️` restrito a `≥ 75%`, `45%–74%` em `🌦️`, promoção de `☀️` em dias secos `≤ 10%` com sinal de céu limpo) e fallback CPTEC-only que preserva o ícone original da fonte e exibe `--%` em vez de `0%`.
- **Cache offline resolvido (`SnapshotCacheCodec`):** persiste o snapshot já consolidado em `SharedPreferences`, com validação de assinatura de cidades e funcionamento mesmo sem conexão.

### 3. Gerenciador (`MainActivity` + `CitiesActivity`)
- **Fluxo único sem confusão:** a aba escolhida na tela principal (**Fim de Semana** ou **Próximos 6 Dias**) controla estritamente todas as ações abaixo dela (`Editar cidades`, `Atualizar`, `+ Na tela inicial`).
- **Listas de cidades 100% separadas:** busque qualquer município brasileiro na base oficial do **CPTEC**, adicione com geocodificação automática, reordene arrastando o ícone **`☰`**, remova com barra inline de **`Desfazer`** (Undo) e veja a dobra de visibilidade do widget (`↑ Visíveis sem rolar • ↓ Aparecem ao rolar`).
- **Versão instalada visível** no topo e no rodapé (`v1.0.1`) + **intervalo de atualização automática configurável** (`15 min`, `30 min`, `1 hora`, `2 horas`, `6 horas` ou `Somente manual`).
- **Material 3 / Ergonomia / Acessibilidade (WCAG 2.2 AA):** suporte nativo a **Edge-to-Edge** (`WindowInsets` + `ime`), alvos de toque `≥ 48 dp`, `LiveRegion`, `contentDescription`, barra de carregamento linear e aviso offline não-bloqueante com **`Tentar novamente`**.

---

## Como baixar e instalar o APK

1. Acesse a [última Release (`v1.0.0`)](https://github.com/pitinga/widget-weather-mobile/releases/latest) ou a aba [Actions](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml) e baixe o arquivo assinado **`rota-clima-rs-vX.Y.Z.apk`** diretamente (sem `.zip`).
2. Instale no Android. Desde a `v0.3.0`, os builds do CI usam **assinatura persistente** via GitHub Secrets — novas versões atualizam por cima **sem precisar desinstalar** e preservando suas listas de cidades.

### Publicação na Google Play Store (AAB)
- O workflow [`.github/workflows/android-play-aab.yml`](.github/workflows/android-play-aab.yml) gera e valida (`jarsigner -verify -strict`) o **`.aab` assinado** (`targetSdk 36`, R8 + `mapping.txt`), com upload manual opcional para a Play Store via `workflow_dispatch`.
- Consulte o guia completo em [docs/guides/play-store-publishing.md](docs/guides/play-store-publishing.md) e a política pública em [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

---

## Stack & Arquitetura

- **Build & Toolchain:** Gradle **9.9.4** (Wrapper `./gradlew`) • Android Gradle Plugin **9.5.3** (Kotlin integrado) • **JDK 21 LTS**
- **Android SDK:** `minSdk 26` • `compileSdk / targetSdk 36` *(Android 16)* • Build Tools `36.0.0`
- **Bibliotecas:** `androidx.core:core-ktx`, `androidx.appcompat`, `androidx.recyclerview`, `androidx.work:work-runtime-ktx`, `kotlinx-coroutines-android`, `junit`

A camada de apresentação (`ui/` e `widget/`) é isolada da busca, parsing e merge (`forecast/`):

```text
app/src/main/java/br/com/pitinga/widgetweather/
├── model/            # City, WidgetListType, DayForecast, WeatherSnapshot, MultiDayWeatherSnapshot
├── forecast/         # ForecastSource, ForecastMerger, ForecastAggregator, SnapshotCacheCodec
│   └── sources/      # SourceHttpClient, CptecSource, OpenMeteoSource
├── data/             # CityStore, CitySearchRepository, CptecParser, WeatherParser, WeatherRepository, WeatherWorker
├── ui/               # MainActivity, CitiesActivity, CitiesAdapter
└── widget/           # WeatherWidgetProvider/Service (Fim de Semana), SixDayWidgetProvider/Service (6 Dias)
```

---

## Build e testes locais

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
```

- Os **30 testes unitários** (`CptecParserTest`: 5, `ForecastMergerTest`: 9, `WeatherParserTest`: 16) validam parsing XML do CPTEC, consenso diurno multi-modelo, fallback sem chuva numérica, deduplicação de lote, cache resolvido, formatação empilhada `Manhã:`/`Tarde:`, modo domingo e previsão de 6 dias.
- A verificação de fronteira garante que `widget/` e `ui/` não referenciam parsers, fontes nem `widgetweather.forecast.*`.
- O APK local é gerado em `app/build/outputs/apk/debug/app-debug.apk` e o AAB em `app/build/outputs/bundle/release/app-release.aab` *(sem a assinatura persistente do CI)*.
- No GitHub Actions, [`.github/workflows/android-apk.yml`](.github/workflows/android-apk.yml) publica o APK versionado (`rota-clima-rs-v<versão>.apk`) e [`.github/workflows/android-play-aab.yml`](.github/workflows/android-play-aab.yml) gera o AAB assinado + `mapping.txt` para a Play Store.

---

## Documentação e governança

- [CHANGELOG.md](CHANGELOG.md) — histórico completo de versões (`v0.1.0` → `v1.0.1`)
- [ROADMAP.md](ROADMAP.md) — fases concluídas e próximas evoluções
- [HANDOFF.md](HANDOFF.md) — checkpoint técnico atual
- [AGENTS.md](AGENTS.md) — regras de engenharia e governança do repositório
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md) — política de privacidade (PT-BR / EN)
- [docs/guides/play-store-publishing.md](docs/guides/play-store-publishing.md) — checklist e guia de publicação na Google Play Store
- [docs/guides/ai-screenshot-review-guide.md](docs/guides/ai-screenshot-review-guide.md) — guia de auditoria visual por IA
