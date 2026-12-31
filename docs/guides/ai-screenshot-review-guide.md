# Guia de Revisão de Capturas de Tela para IA — Rota Clima RS

> **Uso:** Envie este documento junto com as capturas de tela (widgets **Fim de Semana**, **Próximos 6 Dias** e/ou telas do app **Rota Clima RS**) para outra IA executar uma auditoria exaustiva, célula por célula, encontrando erros de dados, lógica, layout e consistência.
> **Referência de regras:** `v0.11.0` • Dispositivo-alvo: Motorola Edge 30 (`1080×2400`, tema AMOLED escuro).

---

## 1. Papel e Regras de Rigor da IA Revisora

1. **Auditoria 100% exaustiva (sem amostragem):** inspecione **todas as cidades e todos os dias** presentes nas imagens (até 16 cidades × 2 dias = 32 células no *Fim de Semana*; até 7 cidades × 6 dias = 42 células nos *Próximos 6 Dias*).
2. **Zero chute em texto pequeno:** nunca adivinhe dígitos, acentos ou emojis borrados.
   - Se você tiver acesso a terminal/Python, **gere recortes ampliados (`2x`–`4x` com `Image.NEAREST`)** antes de concluir (script na Seção 5).
   - Se não tiver terminal e algum valor estiver ilegível, marque explicitamente como `[ilegível]` em vez de supor.
3. **Somente leitura na revisão:** não edite arquivos nem gere código durante a auditoria — entregue primeiro o diagnóstico completo e aguarde autorização.
4. **Separar fatos de hipóteses:** aponte primeiro os erros comprovados nas imagens (com cidade, dia e valores exatos) e só sugira causa no código se tiver verificado os arquivos reais do repositório.
5. **Idioma e clareza:** responda em português, de forma direta e estruturada por severidade.

---

## 2. Especificação Canônica do App (O que DEVE aparecer nas imagens)

### 2.1 Dois widgets independentes
- **Widget 1 — Fim de Semana:**
  - Grade de **2 cidades por linha**, até **16 cidades (8 linhas)** visíveis sem rolagem nem corte inferior.
  - **Sem números** antes do nome da cidade; título e faixa de temperatura **sobrepostos à borda superior** do card.
  - Cada card exibe **`Sábado`** e **`Domingo`** (sem `:`) lado a lado com divisória vertical (exceto aos domingos, quando exibe somente **`Domingo (Hoje)`**).
- **Widget 2 — Próximos 6 Dias:**
  - Lista de **1 cidade por linha**, até **7 cidades** visíveis sem rolagem nem corte inferior.
  - **Sem números** antes do nome da cidade; título e faixa de temperatura **sobrepostos à borda superior** do card.
  - Cada card exibe **6 colunas consecutivas** (`Qui 31`, `Sex 01`, `Sáb 02`, ...), separadas por divisórias verticais sutis.

### 2.2 Regras matemáticas e semânticas (conferir em TODA célula)

| Elemento | Regra esperada | Erros comuns a caçar |
|---|---|---|
| **Temperatura diária** | `min°-max°C` nos **dois** widgets, sempre com `min <= max` e unidade `°C`. | Falta de `C` nos 6 Dias (`20°-28°` em vez de `20°-28°C`); `min > max`; valores absurdos ou placeholders `--°C`. |
| **Badge superior direito do card** | Calculado sobre as **máximas diárias** do card: se `maior_máxima < 25`, deve ser **`<25°C`**; senão, **`<menor_máxima>°-<maior_máxima>°C`** (em domingo único: `<máx>°C`). | Usar a temperatura *mínima* no lugar da menor *máxima*; faixa não bater com os dias exibidos no próprio card. |
| **Cor da borda e do badge (`AlertLevel`)** | Definida pelo **pico das máximas** do card (`peakMax`):<br>• **Verde (`#4ADE80`) — Ideal:** `peakMax < 25` (`<= 24°C`)<br>• **Amarelo (`#FACC15`) — Atenção:** `25 <= peakMax <= 30`<br>• **Vermelho (`#F87171`) — Quente:** `peakMax > 30` (`>= 31°C`) | Card com máx `24°C` em borda amarela; card com máx `25°C` ou `30°C` fora do amarelo; card com máx `31°C` sem borda vermelha; cor do texto do badge diferente da borda. |
| **Chuva por período (`M` / `T`)** | Formato idêntico nos dois widgets: **`M: XX% \| T: YY%`** (com espaço após `:`, sem emoji `💧`, cor azul-gelo `#BAE6FD`, sempre em **1 linha**). Valores `0%..100%`. Em fallback sem fonte numérica de chuva (ex.: apenas `CPTEC`), deve mostrar **`M: --% \| T: --%`** — **nunca** `M: 0% \| T: 0%`. | Divergência `M:25%` vs `M: 25%`; presença de `💧`; quebra em 2 linhas; corte (`...`); **`M: 0% \| T: 0%` em todas as células quando o rodapé mostra só `CPTEC`**. |
| **Ícone (Emoji) vs. Chuva Diurna** | Com chuva numérica presente (`hasRainProbability = true`), regra determinística por **`peakRain = max(M, T)`** (`06h–18h`):<br>• **`peakRain >= 75%`:** **`🌧️`** ou **`⛈️`** (consenso diurno de trovoada).<br>• **`45% <= peakRain <= 74%`:** **`🌦️`** (nunca `☀️`/`🌤️`/`☁️`, nunca `🌧️` e **nunca `⛈️`**).<br>• **`peakRain <= 44%`:** seco (**`☀️`**, **`🌤️`**, **`☁️`** ou **`🌫️`**) — **nunca** `🌦️`/`🌧️`/`⛈️`.<br>• **`peakRain <= 10%`:** permite **`☀️`** quando há sinal real de céu limpo.<br>Em fallback sem chuva numérica (`M: --% \| T: --%`), o ícone da fonte deve ser preservado (ex.: `🌧️`/`🌦️`/`⛈️`). | **Inversão de severidade** (ex.: dia `74%` com `⛈️` ao lado de dia `76%`–`91%` com `🌧️`); contradição entre cidades com o mesmo `peakRain`; ícone de chuva em dia `< 45%` por vazamento de chuva noturna; rebaixamento falso para `🌤️` em fallback só com `CPTEC`. |

### 2.3 Sincronia cruzada entre os dois widgets
Quando houver capturas simultâneas do **Fim de Semana** e dos **Próximos 6 Dias**:
1. Liste todas as cidades que aparecem nos dois widgets.
2. Compare os dias sobrepostos (normalmente `Sáb XX` e `Dom YY`): **`min`, `max`, `M%`, `T%` e ícone** devem ser **100% idênticos**.
3. Verifique se o horário no rodapé (`HH:mm`) é o mesmo nos dois widgets (se os horários forem diferentes, registre que pode haver defasagem de atualização; se o horário for igual e os dados diferirem, marque como **erro P1**).

### 2.4 Rodapé, datas, fuso e legenda
- **Linha 1 (cores):** `● Ideal (< 25°C)  ● Atenção (25–30°C)  ● Quente (> 30°C)` — conferir símbolos, intervalos e cores.
- **Linha 2 (metadados):**
  - *Fim de Semana:* `Sáb DD/MM • Dom DD/MM • Chuva M: Manhã | T: Tarde • HH:mm • <Fontes>` (ou `Dom DD/MM (Hoje) ...`).
  - *Próximos 6 Dias:* `Dia DD/MM – Dia DD/MM • Chuva M: Manhã | T: Tarde • HH:mm • <Fontes>`.
- **Conferências obrigatórias:**
  - As datas do rodapé batem com a 1ª e a última coluna exibidas (incluindo virada de mês/ano, ex.: `Qui 31/12 – Ter 05/01` e `Sáb 02/01 • Dom 03/01`)?
  - A sequência dos dias da semana está correta no calendário (sem pular dia nem duplicar)?
  - O texto da legenda está inteiro (sem `...`) e sem colidir com o botão `↻` à direita?
  - O rótulo `<Fontes>` (ex.: `CPTEC+Multi`) reflete as fontes realmente usadas (não aparece quando não há cache/dados)?

### 2.5 Layout, tipografia, truncamento e ergonomia visual
- **Truncamento de nomes:** inspecione especialmente nomes extensos no *Fim de Semana* (`São Francisco de Paula`, `São José dos Ausentes`, `Presidente Lucena`, `Nova Petrópolis`, `Bento Gonçalves`, `Cambará do Sul`) procurando `...` ou colisão com o badge de temperatura.
- **Respiro lateral nos 6 Dias:** verifique células com dois dígitos em ambos os campos (ex.: `M: 65% | T: 95%`) ou `100%` — o texto não pode encostar nas divisórias verticais (`|`) nem na borda arredondada do card, nem quebrar linha, nem cortar com `...`.
- **Alinhamento:** `Sábado:` / `Domingo:`, ícone+temp e `M/T` centralizados dentro de cada metade; colunas dos 6 Dias com larguras simétricas.
- **Paginação vertical:** todas as 16 cidades (Fim de Semana) e 7 cidades (6 Dias) inteiras dentro da moldura do widget, com a borda inferior do último card e a barra de legenda intactas.
- **Contraste (WCAG AA em AMOLED dark):** legibilidade do texto azul-gelo (`#BAE6FD`), dos rótulos de dia (`#E2E8F0`) e da legenda cinza (`#94A3B8`) sobre `#111824`.

### 2.6 Telas internas do app (quando incluídas nas capturas)
- **Tela principal (`MainActivity`):**
  - Badge de versão no topo e rodapé coerente com a versão em teste (sem placeholder antigo).
  - Prévia dos cards consistente com os widgets reais (`°C`, `M: XX% | T: YY%`, cores e badges).
  - Botões de aba (`Fim de Semana` / `Próximos 6 Dias`), `Editar cidades`, `Atualizar`, `Auto: ...` e `Fixar widget` sem corte nem sobreposição com barras do sistema (status/navegação).
- **Tela de cidades (`CitiesActivity`):**
  - Botão voltar visível com alvo de toque `>= 48dp` e ícone de seta nítido.
  - Título em 1 linha sem quebra órfã + subtítulo `"Lista deste widget • arraste ☰"` + botão `Concluir`.
  - Numeração sequencial (`1..N`) coerente com o widget correspondente.

---

## 3. Procedimento Passo a Passo de Auditoria

Execute nesta ordem exata antes de redigir a resposta:

1. **Identificar cada captura:** anotar qual tela/widget aparece, horário no relógio do Android vs. horário no rodapé do widget e número total de cards visíveis.
2. **Ampliar regiões críticas** (se tiver shell/Python): gerar recortes `2x` do topo, meio, base e `3x`–`4x` da legenda, nomes longos e colunas de 6 dias.
3. **Transcrever mentalmente (ou em rascunho) cada card:**
   - Nome completo (marcar se houver `...`) | Badge | Cor da borda
   - Para cada dia do card: `Rótulo | Ícone | Min–Max | M% | T%`
4. **Executar as 6 verificações sistemáticas:**
   - [ ] Matemática de `min <= max` e cálculo de todos os badges (`<25°C` ou `menorMáx°-maiorMáx°C`).
   - [ ] Mapeamento de cor de borda/badge (`<25` verde, `25–30` amarelo, `>30` vermelho).
   - [ ] Tabela de ícone × `peakRain = max(M, T)` (`<45%` seco, `45–74%` `🌦️`, `>=75%` `🌧️`/`⛈️`, e `<=10%` com `☀️`).
   - [ ] Sincronia cruzada das cidades em comum entre *Fim de Semana* e *Próximos 6 Dias*.
   - [ ] Consistência de legenda, datas de calendário, horário e fontes.
   - [ ] Truncamento, colisão com divisórias/bordas, quebra de linha, unidade `°C`, espaçamento `M: XX% | T: YY%` e corte vertical.
5. **Se tiver acesso ao repositório:** cruzar cada erro visual com o arquivo responsável, verificando também se a fronteira de camadas foi preservada (`ui/` e `widget/` **nunca** podem importar parsers, fontes ou regras de merge de `forecast/`).

---

## 4. Formato Obrigatório da Resposta da IA Revisora

Organize o relatório exatamente nestas seções:

### 1. Erros críticos e de lógica/dados (P0 / P1)
Para cada erro encontrado:
- **Onde:** Widget/Tela → número e nome da cidade → dia/coluna.
- **Observado na imagem:** transcrição literal do que aparece (ex.: `22°-29°C • M: 62% | T: 74% → ⛈️`).
- **Esperado pela regra:** o que deveria aparecer e por quê.
- **Causa no código** *(somente se verificada no repositório)*: arquivo e símbolo/linha.

### 2. Problemas visuais, tipográficos e de formatação (P2 / P3)
- Truncamentos (`...`), proximidade excessiva de divisórias, quebra de linha, desalinhamento, inconsistência de unidade/espaçamento entre widgets, contraste ou corte vertical.

### 3. O que foi auditado e está 100% correto
- Quantidade total de slots auditados (ex.: `32/32` no Fim de Semana, `42/42` nos 6 Dias).
- Resultado da sincronia cruzada (listar as cidades em comum conferidas).
- Validação de badges, cores de borda, corte `45%/75%`, datas/horário e paginação vertical.

### 4. Próximo passo sugerido
- Resumo objetivo das correções propostas, perguntando ao usuário se deseja aplicá-las.

*(Se nenhum erro real for encontrado em alguma categoria, declarar explicitamente "Nenhum erro encontrado" — nunca inventar defeitos para preencher o relatório.)*

---

## 5. Script Opcional de Recorte Ampliado (para IAs com Python/PIL)

```python
from PIL import Image
import os

IMG_WEEKEND = "/caminho/para/screenshot_weekend.png"
IMG_6D = "/caminho/para/screenshot_6d.png"
OUT = "/tmp/audit_crops"
os.makedirs(OUT, exist_ok=True)

for prefix, path in [("wk", IMG_WEEKEND), ("6d", IMG_6D)]:
    im = Image.open(path)
    w, h = im.size
    # Metade superior, centro e inferior em 2x (preservando pixels nítidos)
    boxes = {
        "top": (int(w * 0.02), int(h * 0.06), int(w * 0.98), int(h * 0.45)),
        "mid": (int(w * 0.02), int(h * 0.38), int(w * 0.98), int(h * 0.55)),
        "bot": (int(w * 0.02), int(h * 0.44), int(w * 0.98), int(h * 0.83)),
    }
    for name, box in boxes.items():
        c = im.crop(box)
        c.resize((c.width * 2, c.height * 2), Image.NEAREST).save(f"{OUT}/{prefix}_{name}.png")
    # Legenda do rodapé em 3x
    leg = im.crop((int(w * 0.03), int(h * 0.74), int(w * 0.97), int(h * 0.83)))
    leg.resize((leg.width * 3, leg.height * 3), Image.NEAREST).save(f"{OUT}/{prefix}_leg.png")
```

---

## 6. Mapa Rápido do Código (para IAs com Acesso ao Repositório)

- **Camada de previsão, fontes e merge (regra de negócio):**
  - `app/src/main/java/br/com/pitinga/widgetweather/forecast/ForecastSource.kt` — contrato plugável e enum `WeatherCondition`.
  - `app/src/main/java/br/com/pitinga/widgetweather/forecast/ForecastMerger.kt` — média ponderada, `resolveCondition`, `classifyAlertLevel`, `formatRangeBadge`.
  - `app/src/main/java/br/com/pitinga/widgetweather/forecast/ForecastAggregator.kt` — orquestração de fontes, datas e `sourcesLabel`.
  - `app/src/main/java/br/com/pitinga/widgetweather/forecast/sources/OpenMeteoSource.kt` — consenso multi-modelo diurno (`06h–17h`) ECMWF/GFS/ICON.
  - `app/src/main/java/br/com/pitinga/widgetweather/forecast/sources/CptecSource.kt` — siglas CPTEC/INPE (`cl`/`ps` → `CLEAR`, etc.).
- **Modelos e formatação compartilhada:**
  - `app/src/main/java/br/com/pitinga/widgetweather/model/City.kt` — `DayForecast.rainPeriodSingleLine`, snapshots e `AlertLevel`.
- **Camada de apresentação (isolada — NÃO deve referenciar parsers, fontes ou merge):**
  - `app/src/main/java/br/com/pitinga/widgetweather/widget/WeatherWidgetProvider.kt` e `WeatherWidgetService.kt`
  - `app/src/main/java/br/com/pitinga/widgetweather/widget/SixDayWidgetProvider.kt` e `SixDayWidgetService.kt`
  - `app/src/main/java/br/com/pitinga/widgetweather/ui/MainActivity.kt` e `CitiesActivity.kt`
- **Layouts e tokens visuais:**
  - `app/src/main/res/layout/widget_list_row.xml` e `widget_city_card.xml` (Fim de Semana)
  - `app/src/main/res/layout/widget_six_day_card.xml` (Próximos 6 Dias)
  - `app/src/main/res/layout/widget_weather_grid.xml` (estrutura e barra de legenda)
  - `app/src/main/res/values/colors.xml` (paleta AMOLED e `@color/rain_text`)
