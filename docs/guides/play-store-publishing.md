# Guia de Publicação na Google Play Store — Rota Clima RS

Este guia reúne tudo o que é necessário para enviar o **`.aab` assinado** do **Rota Clima RS** (`br.com.pitinga.widgetweather`) ao **Google Play Console** e habilitar uploads automáticos via GitHub Actions.

---

## 1. Resumo técnico e conformidade (2026)

| Item | Valor configurado |
| :--- | :--- |
| **Application ID** | `br.com.pitinga.widgetweather` |
| **Versão atual** | `1.0.1` (`versionCode = 34`) |
| **SDK** | `minSdk = 26` • `compileSdk = 36` • `targetSdk = 36` *(Android 16 — requisito obrigatório do Google Play desde 31/08/2026)* |
| **Otimização** | R8 ativo (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`) + `mapping.txt` |
| **Tráfego de rede** | Somente HTTPS (`android:usesCleartextTraffic="false"`) |
| **Backup Android 12–16** | `backup_rules.xml` e `data_extraction_rules.xml` (salvam `cities_prefs.xml` e `weather_sync_prefs.xml`; excluem `weather_cache.xml`) |
| **Permissões** | `INTERNET` e `ACCESS_NETWORK_STATE` *(sem localização GPS, câmera, contatos ou notificações)* |
| **Workflow de AAB** | [`.github/workflows/android-play-aab.yml`](../../.github/workflows/android-play-aab.yml) |
| **Política de Privacidade** | `https://github.com/pitinga/widget-weather-mobile/blob/main/PRIVACY_POLICY.md` |

---

## 2. Ativos gráficos e textos prontos para a ficha da loja

### Imagens prontas no repositório
- **Ícone de alta resolução (`512 × 512` PNG):** `docs/play-store/ic_launcher_512.png`
- **Gráfico de recurso (`1024 × 500` PNG):** `docs/play-store/feature-graphic-1024x500.png`
- **Capturas reais de smartphone (mínimo 2 exigidas):**
  - `docs/images/widget-fim-de-semana.png`
  - `docs/images/widget-proximos-6-dias.png`
  - `docs/images/gerenciador-cidades.png`

### Textos da ficha (PT-BR)
- **Nome do app (máx. 30 caracteres):**  
  `Rota Clima RS` *(13 caracteres)*
- **Descrição curta (máx. 80 caracteres):**  
  `Widgets AMOLED de clima: Fim de Semana e 6 Dias com CPTEC + Open-Meteo.` *(71 caracteres)*
- **Descrição completa (máx. 4000 caracteres):**
  ```text
  Acompanhe a previsão do tempo direto na tela inicial com dois widgets nativos, leves e otimizados para telas AMOLED escuras.

  • Widget Fim de Semana: 2 cidades por linha (até 16 visíveis sem rolar), com Sábado e Domingo (ou apenas Domingo Hoje aos domingos).
  • Widget Próximos 6 Dias: 1 cidade por linha (até 7 visíveis sem rolar) com 6 dias consecutivos, temperatura mínima/máxima e chance de chuva.
  • Leitura rápida: cards com borda colorida por faixa de calor (< 25°C verde, 25–30°C amarelo, > 30°C vermelho), nome sobreposto à borda e chuva por extenso (Manhã / Tarde).
  • Previsão multi-fonte sem anúncios: combina CPTEC/INPE (60%) com Open-Meteo (40% — consenso diurno ECMWF, GFS e ICON), com cache offline e botão de atualização rápida (↻).
  • Listas independentes: busque qualquer município brasileiro no CPTEC, reordene arrastando (☰), desfaça remoções e escolha o intervalo de atualização automática (15 min a 6h ou manual).

  Privacidade em primeiro lugar: não exige conta, não exibe anúncios, não coleta dados pessoais e não usa a localização GPS do dispositivo.
  ```
- **Notas da versão (`whatsnew-pt-BR`, ≤ 500 caracteres):**  
  Mantidas em `distribution/whatsnew/whatsnew-pt-BR`.

---

## 3. Respostas do formulário "Segurança dos dados" (Data Safety)

1. **O app coleta ou compartilha algum dos tipos de dados de usuário obrigatórios?** → **Não**
   *(As requisições enviam apenas código/nome ou coordenadas da cidade escolhida para CPTEC/INPE e Open-Meteo — nunca dados pessoais nem localização do aparelho.)*
2. **Todos os dados são criptografados em trânsito?** → **Sim** (HTTPS obrigatório)
3. **O app possui SDKs de anúncios / analytics / rastreamento?** → **Não**
4. **Classificação de conteúdo / Público-alvo:** App utilitário de clima (livre para todas as idades, sem conteúdo restrito, sem compras no app).
5. **Categoria sugerida:** Clima (*Weather*).

---

## 4. Primeiro envio manual (obrigatório pelo Google Play)

A Google Play Developer API exige que o **primeiro** `.aab` seja enviado manualmente pelo Play Console:

1. Dispare ou baixe o artefato mais recente do workflow **Android Play Store AAB**:
   - `rota-clima-rs-v<versão>-vc<versionCode>.aab`
   - `rota-clima-rs-v<versão>-vc<versionCode>-mapping.txt`
2. No [Google Play Console](https://play.google.com/console), crie o app (**Rota Clima RS**, idioma padrão *Português (Brasil)*, tipo *App*, *Gratuito*).
3. Ative o **Play App Signing** (recomendado pelo Google Play).
   - *Observação:* se você usar uma keystore dedicada de upload separada da `ANDROID_KEYSTORE_*`, cadastre os 4 secrets opcionais `PLAY_UPLOAD_KEYSTORE_BASE64`, `PLAY_UPLOAD_KEYSTORE_PASSWORD`, `PLAY_UPLOAD_KEY_ALIAS` e `PLAY_UPLOAD_KEY_PASSWORD`. Caso contrário, o workflow reutiliza automaticamente a keystore persistente existente (`ANDROID_KEYSTORE_*`).
4. Preencha **Ficha da loja**, **Política de Privacidade**, **Acesso ao app** (sem login), **Anúncios** (não contém anúncios), **Classificação de conteúdo**, **Público-alvo** e **Segurança dos dados**.
5. Crie uma release na faixa **Teste interno** (*Internal testing*) e envie o `.aab` + o arquivo de desofuscação `mapping.txt` (em *Explorer / App Bundle → Downloads → Arquivo de desofuscação* ou diretamente no upload da release).
6. Para contas pessoais criadas após novembro/2023, conclua o teste fechado exigido pelo Google (verifique no painel do Play Console o número mínimo de testadores e dias) antes de promover para **Produção**.

---

## 5. Como habilitar o upload automático pelo GitHub Actions

Depois do primeiro upload manual:

1. No Google Cloud vinculado ao Play Console, ative a **Google Play Android Developer API**.
2. Crie uma **Service Account** e gere uma chave JSON.
3. No **Google Play Console → Usuários e permissões**, convide o e-mail da Service Account concedendo permissão apenas ao app **Rota Clima RS** para criar/editar releases (teste interno/produção conforme desejado).
4. No GitHub → **Settings → Secrets and variables → Actions**, crie o secret:
   - `PLAY_SERVICE_ACCOUNT_JSON` (conteúdo integral do JSON da Service Account)
5. Execute o workflow **Android Play Store AAB** via **`Run workflow` (`workflow_dispatch`)**:
   - `publish_to_play`: `true`
   - `play_track`: `internal` (padrão seguro) → `alpha` → `beta` → `production`
   - `release_status`: `draft` (padrão seguro) ou `completed`

> **Regra de segurança:** pushes de código ou tags `v*` **nunca** publicam automaticamente na Play Store — apenas geram, validam (`jarsigner -verify -strict`) e armazenam o `.aab` e o `mapping.txt` por 90 dias. A publicação exige disparo manual explícito com `publish_to_play=true`.
