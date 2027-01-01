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
