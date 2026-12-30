# Roadmap

## Objetivo
Oferecer um widget Android nativo, leve e gratuito para acompanhar rapidamente a previsão de fim de semana de rotas/cidades do Rio Grande do Sul em tela cheia.

## v0.1.0 — Base (implementado)
- Widget nativo `AppWidgetProvider` em grade **2 × 7** (otimizado para Motorola Edge 30, `1080 × 2400`).
- 14 cidades padrão do RS com dados em lote da Open-Meteo (sem chave de API).
- Bordas coloridas dinâmicas (`< 25°C` verde, `25–30°C` amarelo, `> 30°C` vermelho).
- Cache offline, `WorkManager` periódico (60 min) e toque para atualizar.
- `MainActivity` com prévia ao vivo e botão **Fixar Widget**.
- Workflow GitHub Actions para testes e geração automática do `.apk`.

## v0.2.0 — Personalização (planejado)
- Tela de configurações para adicionar, remover e reordenar cidades.
- Ajuste dos limites de temperatura das cores.
- Intervalo de atualização configurável (30 min / 1 h / 3 h) e opção de tema translúcido.
- Tamanhos compactos (`4×2` / `4×4`) além da tela cheia.

## v0.3.0 — Rotas e alertas (proposta)
- Múltiplos perfis de rota (ex.: *Serra Gaúcha*, *Litoral*, *Semana*).
- Notificação resumida na sexta-feira antes da viagem.
- Destaque visual para chuva forte (`> 60%`).
