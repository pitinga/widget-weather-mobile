# Rota Clima RS (`widget-weather-mobile`)

[![Android APK Build](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml/badge.svg)](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/pitinga/widget-weather-mobile?label=release)](https://github.com/pitinga/widget-weather-mobile/releases/latest)
[![Android API](https://img.shields.io/badge/Android-API%2026%E2%80%9335-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Gradle](https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle&logoColor=white)](https://gradle.org/)

Aplicativo Android nativo (**Kotlin** + `AppWidgetProvider` + `RemoteViewsService` + `WorkManager`) com **dois widgets de previsão do tempo independentes e roláveis**, sem depender de KWGT ou chaves de API pagas.

Otimizado para telas AMOLED 20:9 (**Motorola Edge 30**, `1080 × 2400`) e totalmente redimensionável (`horizontal|vertical`).

---

## Principais funcionalidades (`v0.8.2`)

### 1. Dois widgets nativos independentes com rolagem
| Widget | Layout | Capacidade visível sem rolar | Destaque |
| :--- | :--- | :--- | :--- |
| **Fim de Semana** | 2 cidades por linha | Até **16 cidades** (8 linhas) | Mostra Sábado e Domingo; aos domingos exibe somente **`Domingo (Hoje):`** |
| **Próximos 6 Dias** | 1 cidade por linha | Até **7 cidades** | 6 dias consecutivos a partir de hoje com ícone, `min°–max°` e `% chuva` |

- **Prévias compactas `4 × 2`** no seletor de widgets do Android (redimensionáveis livremente até tela cheia na tela inicial) e **ícone adaptativo AMOLED** sem borda branca.
- **Bordas dinâmicas por temperatura máxima do período:**
  - Verde: **Ideal** (`< 25°C`)
  - Amarelo: **Atenção** (`25°C` a `30°C`)
  - Vermelho: **Quente** (`> 30°C`)
- **Botão `↻` no canto inferior direito do widget:** muda imediatamente para `…` + `"Atualizando previsão..."` e exibe o horário exato da última atualização (`HH:mm`) ao concluir.

### 2. Motor de previsão multi-fonte (sem API key)
- **Fonte principal (60%):** [CPTEC/INPE](https://servicos.cptec.inpe.br/) (`previsao.xml` de 7 dias, consultado em paralelo).
- **Fonte auxiliar (40%):** [Open-Meteo](https://open-meteo.com/) em chamada única em lote combinando **ECMWF (`ecmwf_ifs025`)**, **GFS (`gfs_seamless`)** e **ICON (`icon_seamless`)** para ajuste fino de temperaturas e probabilidade de chuva (`%`).
- **Cache local offline** com validação de assinatura de cidades (`SharedPreferences`), preservando os dados mesmo sem conexão.

### 3. Gerenciador (`MainActivity` + `CitiesActivity`)
- **Fluxo único sem confusão:** a aba escolhida na tela principal (**Fim de Semana** ou **Próximos 6 Dias**) controla estritamente todas as ações abaixo dela (`Editar cidades`, `Atualizar`, `+ Na tela inicial`).
- **Listas de cidades 100% separadas:** busque qualquer município brasileiro na base oficial do **CPTEC**, adicione com geocodificação automática, reordene arrastando o ícone **`☰`**, remova com barra inline de **`Desfazer`** (Undo) e veja a dobra de visibilidade do widget (`↑ Visíveis sem rolar • ↓ Aparecem ao rolar`).
- **Versão instalada visível** no topo e no rodapé (`v0.8.2`) + **intervalo de atualização automática configurável** (`15 min`, `30 min`, `1 hora`, `2 horas`, `6 horas` ou `Somente manual`).
- **Material 3 / Ergonomia / Acessibilidade (WCAG 2.2 AA):** suporte nativo a **Edge-to-Edge** (`WindowInsets` + `ime`), alvos de toque `≥ 48 dp`, `LiveRegion`, `contentDescription`, barra de carregamento linear e aviso offline não-bloqueante com **`Tentar novamente`**.

---

## Como baixar e instalar o APK

1. Acesse a [última Release](https://github.com/pitinga/widget-weather-mobile/releases/latest) ou a aba [Actions](https://github.com/pitinga/widget-weather-mobile/actions/workflows/android-apk.yml).
2. Baixe o arquivo **`rota-clima-rs-vX.Y.Z.apk`** diretamente (sem `.zip`).
3. Instale no Android. A partir da `v0.3.0`, todos os builds do CI usam **assinatura persistente** via GitHub Secrets — novas versões atualizam por cima **sem precisar desinstalar** e preservando suas listas de cidades.

---

## Stack & Arquitetura

- **Build & Toolchain:** Gradle **9.9.4** (Wrapper `./gradlew`) • Android Gradle Plugin **9.5.3** (Kotlin integrado) • **JDK 21 LTS**
- **Android SDK:** `minSdk 26` • `compileSdk / targetSdk 35` • Build Tools `36.0.0`
- **Bibliotecas:** `androidx.core:core-ktx`, `androidx.appcompat`, `androidx.recyclerview`, `androidx.work:work-runtime-ktx`, `kotlinx-coroutines-android`, `junit`

```text
app/src/main/java/br/com/pitinga/widgetweather/
├── model/          # City, WidgetListType, WeatherSnapshot, MultiDayWeatherSnapshot
├── data/           # CityStore, CitySearchRepository, CptecParser, WeatherParser, WeatherRepository, WeatherWorker
├── ui/             # MainActivity, CitiesActivity, CitiesAdapter
└── widget/         # WeatherWidgetProvider/Service (Fim de Semana), SixDayWidgetProvider/Service (6 Dias)
```

---

## Build e testes locais

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

- Os 18 testes unitários (`CptecParserTest` e `WeatherParserTest`) validam parsing XML do CPTEC, fusão multi-fonte, modo domingo e previsão de 6 dias.
- O APK local é gerado em `app/build/outputs/apk/debug/app-debug.apk`.
- No GitHub Actions, o workflow [`.github/workflows/android-apk.yml`](.github/workflows/android-apk.yml) roda os testes com **0 avisos** e publica o APK versionado (`rota-clima-rs-v<versão>.apk`).

---

## Documentação e governança

- [CHANGELOG.md](CHANGELOG.md) — histórico completo de versões (`v0.1.0` → `v0.8.2`)
- [ROADMAP.md](ROADMAP.md) — fases concluídas e próximas evoluções
- [HANDOFF.md](HANDOFF.md) — checkpoint técnico atual
- [AGENTS.md](AGENTS.md) — regras de engenharia e governança do repositório
