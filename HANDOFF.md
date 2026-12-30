# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `63a77da` (`Initial commit`)
- **Objetivo autorizado:** Criar a v0.1.0 nativa Android (Kotlin + `AppWidgetProvider` + `WorkManager` + Open-Meteo) otimizada para Motorola Edge 30 (`1080 × 2400`, 20:9), configurar workflow CI para geração de APK e inicializar `.agents/` com o conteúdo de `pitinga/ai-agent-skills/.agents`.

## Mudanças realizadas
- Estrutura Android nativa criada em `app/` (Gradle 8.8, AGP 8.5.2, Kotlin 1.9.24, `minSdk 26`, `compileSdk / targetSdk 35`):
  - `model/City.kt`: 14 cidades padrão do RS e modelos de domínio (`AlertLevel`, `CityForecast`, `WeatherSnapshot`).
  - `data/WeatherParser.kt`: URL em lote Open-Meteo, resolução de sábado/domingo, classificação térmica (`< 25°C` verde, `25–30°C` amarelo, `> 30°C` vermelho) e mapeamento de códigos WMO.
  - `data/WeatherRepository.kt`: requisição HTTP em lote + cache local em `SharedPreferences`.
  - `data/WeatherWorker.kt`: sincronização periódica (60 min) e sob demanda via `WorkManager`.
  - `widget/WeatherWidgetProvider.kt`: widget nativo `RemoteViews` em grade **2 × 7** usando `addView` por card (sem colisão de IDs), bordas com brilho AMOLED e toque para atualizar.
  - `ui/MainActivity.kt`: prévia ao vivo em tema escuro AMOLED, botão **Atualizar** e botão **Fixar Widget** (`requestPinAppWidget`).
- Workflow CI criado em `.github/workflows/android-apk.yml` (testes + `assembleDebug` + upload de artifact).
- Conteúdo de `pitinga/ai-agent-skills/.agents` copiado para `.agents/`.
- Documentação atualizada: `README.md`, `ROADMAP.md`, `CHANGELOG.md`, `HANDOFF.md`.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 2m 43s.
- `WeatherParserTest`: **8 testes, 0 falhas, 0 erros, 0 ignorados**.
- APK debug gerado: `app/build/outputs/apk/debug/app-debug.apk` (3,5 MB).
- Teste visual em aparelho físico Motorola Edge 30: **NOT RUN** (sem emulador/dispositivo conectado neste ambiente).

## Limitações / observações
- O AGP 8.5.2 emitiu aviso de compatibilidade para `compileSdk = 35` (compila normalmente; migrar para AGP mais recente em iteração futura).
- Build de release assinado ainda não configurado.

## Próximo passo
Instalar o APK debug no Motorola Edge 30, tocar em **Fixar Widget** no app, redimensionar para tela cheia e registrar eventuais ajustes finos de tipografia/espaçamento antes de iniciar a `v0.2.0` (personalização de cidades e limites).
