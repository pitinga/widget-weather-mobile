---
goal: "Concluir preparação e estratégia de publicação na Google Play Store (AAB assinado, rebranding nacional e novo ícone)"
version: "1.0.1"
date_created: "2026-12-31"
last_updated: "2026-12-31"
owner: "pitinga"
status: In progress
tags: [infrastructure, google-play, aab, r8, branding, release]
---

# Introduction
Este plano registra o que já foi implementado para preparar o app para a Google Play Store (`v1.0.1`, `versionCode = 34`, Android 16 / `targetSdk = 36`) e consolida as decisões pendentes para a retomada (arquitetura de build/assinatura, nome/identificador nacional e novo ícone).

> **Escopo público:** este documento contém apenas decisões técnicas e opções arquiteturais públicas, sem credenciais, tokens ou detalhes internos privados.

## 1. Requirements & Constraints
- **REQ-001**: Gerar `.aab` de `release` com `compileSdk = 36` e `targetSdk = 36` (exigência do Google Play desde 31/08/2026).
- **REQ-002**: Manter otimização R8 (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`) e arquivar `mapping.txt` junto ao `.aab` para desofuscação de stack traces no Play Console.
- **REQ-003**: Definir nome comercial e `applicationId` sem restringir o aplicativo ao RS **antes** do primeiro upload na Play Store (pois o `applicationId` é imutável após a criação da ficha).
- **REQ-004**: Criar novo ícone adaptativo AMOLED e atualizar os gráficos da loja (`512×512` e `1024×500`).
- **SEC-001**: Nunca expor keystores, senhas ou JSON de conta de serviço no repositório; usar GitHub Secrets / Environments com menor privilégio e tráfego exclusivamente HTTPS (`usesCleartextTraffic="false"`).
- **SEC-002**: Qualquer usuário logado no GitHub consegue baixar *Artifacts* de repositórios públicos (mesmo que a janela anônima oculte o botão). Avaliar isolamento de binários assinados em repositório privado antes da distribuição na Play Store.
- **CON-001**: Não disparar publicação automática para a Play Store em `push` ou criação de tags; exigir disparo manual explícito (`workflow_dispatch`).
- **CON-002**: Nesta etapa (`[skip ci]`), nenhum workflow foi disparado no GitHub Actions.
- **PAT-001**: Preservar a separação entre camada de apresentação (`ui/`, `widget/`) e camada de previsão (`forecast/`), além das chaves `SharedPreferences` existentes (`selected_cities`, `selected_cities_6d`).

## 2. Estado já implementado localmente (`v1.0.1` / `versionCode = 34`)
- `app/build.gradle.kts`: `compileSdk = 36`, `targetSdk = 36`, `versionCode = 34`, `versionName = "1.0.1"`, R8 (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`) e `signingConfig` `release` lendo `RELEASE_KEYSTORE_*` com fallback para `KEYSTORE_*`.
- `app/proguard-rules.pro`: regras R8 preservando `SourceFile,LineNumberTable`, `WeatherWorker` e `widget.**`.
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`: HTTPS obrigatório e regras de backup Android 12–16 (preservando `cities_prefs.xml` e `weather_sync_prefs.xml`, excluindo `weather_cache.xml`).
- `.github/workflows/android-play-aab.yml`: workflow pronto para `tags: v*` e `workflow_dispatch` (`publish_to_play: false` por padrão, `play_track: internal`, `release_status: draft`), validando `jarsigner -verify -strict`, gerando `.aab` + `mapping.txt` e suportando upload opcional via `r0adkll/upload-google-play@v1.1.5` (pinado por SHA).
- `PRIVACY_POLICY.md`: política de privacidade pública (PT-BR e resumo EN).
- `distribution/whatsnew/whatsnew-pt-BR`: notas da versão (392 caracteres, dentro do limite de 500).
- `docs/play-store/ic_launcher_512.png` (`512×512`) e `docs/play-store/feature-graphic-1024x500.png` (`1024×500`): rascunho atual baseado no ícone vigente.
- `docs/guides/play-store-publishing.md`: checklist completo de Play Console, textos da ficha e respostas de *Data Safety*.
- `README.md`, `ROADMAP.md`, `CHANGELOG.md`, `HANDOFF.md`, `activity_main.xml`, `SourceHttpClient.kt`, `docs/guides/README.md`, `docs/guides/ai-screenshot-review-guide.md`: sincronizados para `v1.0.1` e API 36.

## 3. Decisões pendentes & Alternativas

### 3.1 Arquitetura de build e download de binários
- **ALT-001 (Recomendada para controle de binários — Repositório privado dedicado):**
  - Repositório público mantém apenas CI de testes e validação de AAB com **chave descartável**, sem `upload-artifact` e sem secrets de produção.
  - Repositório privado dedicado executa o pipeline em etapas separadas:
    1. `prepare`: valida o commit aprovado na `main` do repo público.
    2. `build`: gera `unsigned.aab` **sem acesso a secrets**.
    3. `sign`: roda em GitHub **Environment** específico do app, assina com `jarsigner` (PKCS12), valida via `bundletool validate` + SHA-256 do certificado e gera `BUILD.txt` + `SHA256SUMS.txt`.
    4. `archive`: cria Release privada com `.aab`, `mapping.txt`, `BUILD.json` e `SHA256SUMS.txt`, garantindo `versionCode` crescente.
    5. Upload opcional à Play Store via `workflow_dispatch`.
- **ALT-002 (Reaproveitar pipeline privado central existente):** adicionar um job/workflow Gradle/Kotlin ao repositório privado central de builds já existente, com Environment dedicado para este aplicativo.
- **ALT-003 (Manter tudo neste repositório público):** manter `.github/workflows/android-play-aab.yml` aqui. Os secrets continuam protegidos em `tags`/`workflow_dispatch`, mas qualquer conta logada no GitHub consegue baixar os *Artifacts* publicados.

### 3.2 Reaproveitamento de chaves e credenciais
- **Service Account (`PLAY_SERVICE_ACCOUNT_JSON`):** pode ser **compartilhada** entre todos os apps da mesma conta Google Play Console (basta conceder permissão ao novo app em *Usuários e permissões*).
- **Upload Keystore (`.jks`/`.p12`):** manter **1 keystore e 1 Environment dedicado por app** (`PLAY_UPLOAD_KEYSTORE_BASE64`, `PLAY_UPLOAD_KEYSTORE_PASSWORD`, `PLAY_UPLOAD_KEY_ALIAS` — e `PLAY_UPLOAD_KEY_PASSWORD` se distinta). É possível reaproveitar a keystore persistente já existente (`ANDROID_KEYSTORE_*`) como Upload Key dedicada ou gerar uma nova alinhada ao novo nome.
- **`applicationId`:** único por app e imutável após o primeiro envio na Play Store.

### 3.3 Novo nome (escopo nacional), `applicationId` e cidades padrão
- **Sugestões de nome (≤ 30 caracteres):**
  - `Rota Clima` (evolução direta, sem restringir ao RS)
  - `Clima na Tela` (destaca widgets na tela inicial)
  - `Painel Clima` (destaca grid multi-cidades)
  - `Clima Rota` / `Clima Brasil`
- **`applicationId`:** decidir entre manter `br.com.pitinga.widgetweather` (atualização direta sobre instalações existentes) ou padronizar para `com.pitinga.<slug>` **antes** do 1º envio à loja (exigirá uma única reinstalação em aparelhos de teste).
- **Cidades padrão (`DefaultCities`):** decidir se mantém a rota RS atual como exemplo ou troca por capitais/cidades de diferentes regiões do Brasil.

### 3.4 Novo ícone e banner da Play Store
- Gerar **3 propostas visuais** para aprovação antes de aplicar no app:
  - **Opção A:** minimalista AMOLED — sol + nuvem com borda/anel gradiente verde → amarelo → vermelho (identidade dos cards).
  - **Opção B:** painel/widget — grade estilizada de micro-ícones climáticos sobre fundo `#0B1018`.
  - **Opção C:** rota/viagem — marcador/estrada estilizada combinada a sol e nuvem em alto contraste.

## 4. Implementation Steps (Retomada)
### Implementation Phase 1 — Decisões e rebranding
- **GOAL-001**: Fechar arquitetura de build, nome comercial, `applicationId`, cidades padrão e ícone definitivo.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-001 | Definir arquitetura de build (`ALT-001`, `ALT-002` ou `ALT-003`) | No | |
| TASK-002 | Definir nome final, `applicationId` (`br.com.pitinga.widgetweather` vs `com.pitinga.<slug>`) e lista padrão `DefaultCities` | No | |
| TASK-003 | Gerar 3 propostas de ícone, aprovar 1 e atualizar `ic_launcher_*`, `docs/play-store/ic_launcher_512.png` e `docs/play-store/feature-graphic-1024x500.png` | No | |

### Implementation Phase 2 — Pipeline final e publicação
- **GOAL-002**: Validar `.aab` assinado no CI com `lintVitalRelease` verde e preparar 1º envio no Play Console.
| Task | Description | Completed | Date |
|---|---|---|---|
| TASK-004 | Ajustar workflow conforme a arquitetura escolhida (incluindo `bundletool validate`, `SHA256SUMS.txt` e Environment dedicado se privado) | No | |
| TASK-005 | Executar CI real (`testDebugUnitTest`, `lintVitalRelease`, `bundleRelease` e verificação de assinatura do `.aab`) | No | |
| TASK-006 | Realizar 1º upload manual do `.aab` + `mapping.txt` no Google Play Console (e opcionalmente cadastrar `PLAY_SERVICE_ACCOUNT_JSON` para futuros envios via `workflow_dispatch`) | No | |

## 5. Dependencies
- **DEP-001**: Conta Google Play Console ativa e criação manual inicial do app antes do primeiro upload via API.
- **DEP-002**: Aprovação do usuário para nome, `applicationId`, cidades padrão, ícone e escolha entre `ALT-001` / `ALT-002` / `ALT-003`.

## 6. Files
- **FILE-001**: `.github/workflows/android-play-aab.yml` — workflow de build/assinatura/publicação opcional de `.aab`.
- **FILE-002**: `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml` — SDK 36, R8, HTTPS-only e regras de backup.
- **FILE-003**: `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml` — regras Android 12–16.
- **FILE-004**: `PRIVACY_POLICY.md`, `distribution/whatsnew/whatsnew-pt-BR`, `docs/guides/play-store-publishing.md` — documentação e textos da loja.
- **FILE-005**: `docs/play-store/ic_launcher_512.png`, `docs/play-store/feature-graphic-1024x500.png` — gráficos atuais (rascunho até escolha do novo ícone).

## 7. Testing
- **TEST-001**: Fronteira de camadas (`widget/` e `ui/` sem imports de parsers, fontes ou `widgetweather.forecast.*`) — **CLEAN** em `2026-12-31`.
- **TEST-002**: `./gradlew testDebugUnitTest assembleDebug --no-daemon` — **BUILD SUCCESSFUL in 1m 08s** (`30/30` testes JUnit passando) em `2026-12-31`.
- **TEST-003**: `./gradlew bundleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease --no-daemon` — **BUILD SUCCESSFUL in 47s** (`app-release.aab`: `1.6M`, `mapping.txt`: `7.9M`; `lintVitalAnalyzeRelease` pulado localmente por `HTTP 429` temporário do Maven Central na VM).
- **TEST-004**: Execução real no GitHub Actions (`lintVitalRelease` + assinatura + `jarsigner -verify -strict`) — **NOT RUN** (aguarda retomada após decisões acima).
- **TEST-005**: QA visual em aparelho físico Motorola Edge 30 do build R8 `release` — **NOT RUN**.

## 8. Risks & Assumptions
- **RISK-001**: Mudar `applicationId` após o 1º upload no Play Console exige criar um novo app na loja. Mitigação: decidir antes da `TASK-006`.
- **RISK-002**: Regras R8 podem remover classes carregadas por reflexão se novas dependências forem adicionadas. Mitigação: testar o build `release` instalado no aparelho físico (`TEST-005`) antes da produção.
- **RISK-003**: Publicar *Artifacts* em repo público permite download por qualquer conta autenticada no GitHub. Mitigação: adotar `ALT-001` ou `ALT-002` caso deseje restringir o acesso.
- **ASSUMPTION-001**: Os nomes de secrets `PLAY_UPLOAD_KEYSTORE_*` e `PLAY_SERVICE_ACCOUNT_JSON` serão criados no Environment/repositório escolhido na retomada.

## 9. Related Specifications / Further Reading
- [docs/guides/play-store-publishing.md](../guides/play-store-publishing.md)
- [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md)
- [HANDOFF.md](../../HANDOFF.md)
- [ROADMAP.md](../../ROADMAP.md)
