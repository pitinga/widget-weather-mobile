# widget-weather-mobile

Widget Android nativo (**Kotlin** + `AppWidgetProvider` + `WorkManager`) que exibe a previsão de fim de semana em grade **2 × 7** para **14 cidades do Rio Grande do Sul**, com dados gratuitos da **Open-Meteo** (sem chave de API).

Otimizado para tela cheia em smartphones 20:9 (**Motorola Edge 30**, `1080 × 2400`).

## Funcionalidades (v0.1.0)
- **Widget nativo em tela cheia** (sem depender de KWGT ou apps pagos).
- **14 cidades do RS** (Porto Alegre → Serra Gaúcha) com Sábado e Domingo (mín–máx, ícone e `% chuva`).
- **Bordas dinâmicas com brilho AMOLED** pela máxima do fim de semana:
  - Verde: Ideal (`< 25°C`)
  - Amarelo: Atenção (`25°C` a `30°C`)
  - Vermelho: Quente (`> 30°C`)
- **Requisição única em lote** à Open-Meteo + cache local offline em `SharedPreferences`.
- **Atualização automática** a cada 60 minutos via `WorkManager` + toque no widget para atualizar.
- **App auxiliar (`MainActivity`)** com prévia ao vivo, botão **Atualizar** e botão **Fixar Widget** em 1 toque (`requestPinAppWidget`).

## Stack
- **Linguagem:** Kotlin 1.9.24
- **Build:** Gradle 8.8 + AGP 8.5.2 (JDK 17+)
- **Android SDK:** `minSdk 26`, `compileSdk / targetSdk 35`
- **API:** [Open-Meteo Forecast API](https://open-meteo.com/)

## Build e testes
```bash
gradle testDebugUnitTest
gradle assembleDebug
```
O APK gerado fica em `app/build/outputs/apk/debug/app-debug.apk`.
No GitHub, o workflow [android-apk.yml](.github/workflows/android-apk.yml) roda testes e publica o APK nos *Artifacts*.

## Navegação
- [AGENTS.md](AGENTS.md) — governança e regras de engenharia
- [HANDOFF.md](HANDOFF.md) — estado atual e próximos passos
- [ROADMAP.md](ROADMAP.md) — fases planejadas
- [CHANGELOG.md](CHANGELOG.md) — histórico de versões
