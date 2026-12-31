# Roadmap

## Objetivo
Oferecer um aplicativo Android nativo, leve e gratuito com widgets de previsão do tempo otimizados para telas AMOLED 20:9 (**Motorola Edge 30**) e rotas/cidades do Rio Grande do Sul.

## Concluído (`v0.1.0` → `v0.8.2`)
- **Dois widgets nativos roláveis (`ListView`):** **Fim de Semana** (2 cidades/linha, até 16 visíveis sem rolar + modo *Domingo (Hoje)*) e **Próximos 6 Dias** (1 cidade/linha, até 7 visíveis sem rolar).
- **Motor multi-fonte:** **CPTEC/INPE (60%)** + **Open-Meteo (40% — ECMWF, GFS, ICON)** com cache offline e validação de assinatura de cidades.
- **Listas de cidades independentes:** busca de municípios brasileiros no CPTEC, reordenação arrastando (`☰`), **Desfazer** inline e divisor de dobra do widget.
- **Atualização flexível:** botão `↻` no widget com feedback instantâneo e horário (`HH:mm`), mais **intervalo automático configurável** (`15 min`, `30 min`, `1h`, `2h`, `6h`, `Manual`) e versão visível no gerenciador.
- **UX & Identidade:** Edge-to-Edge (`WindowInsets` + `ime`), tokens Material 3, acessibilidade WCAG 2.2 AA (`≥ 48 dp`), ícone adaptativo e prévias compactas `4 × 2` no seletor de widgets.
- **CI/CD & Assinatura:** Gradle `9.9.4` (Wrapper) + AGP `9.5.3` (Kotlin integrado), JDK 21 LTS, assinatura persistente via Secrets, artefato `rota-clima-rs-vX.Y.Z.apk` e GitHub Release `v0.8.2`.

## Próximas evoluções (proposta)
- Publicação automática do `.apk` nos *Assets* da GitHub Release ao criar tags `v*`.
- Ajuste personalizado dos limites de temperatura das cores (hoje fixos em `< 25°C` / `25–30°C` / `> 30°C`).
- Opção de tema translúcido/opacidade configurável nos widgets.
- Notificação resumida opcional na sexta-feira com destaque para chuva forte (`> 60%`).
