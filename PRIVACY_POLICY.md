# Política de Privacidade — Rota Clima RS

**Última atualização:** 31 de dezembro de 2026  
**Desenvolvedor:** pitinga (`br.com.pitinga.widgetweather`)

## Resumo (PT-BR)
O aplicativo **Rota Clima RS** não coleta, não armazena em servidores próprios, não vende e não compartilha nenhum dado pessoal com terceiros.

### 1. Dados armazenados localmente no dispositivo
Todas as preferências do usuário ficam salvas exclusivamente no aparelho (via `SharedPreferences`):
- Listas de cidades selecionadas e sua ordem (`cities_prefs.xml`).
- Intervalo de atualização automática escolhido (`weather_sync_prefs.xml`).
- Cache local da última previsão meteorológica (`weather_cache.xml`), excluído do backup em nuvem do Android.

Não há criação de conta, login, anúncios, rastreadores (trackers), SDKs de analytics nem coleta de localização GPS do dispositivo.

### 2. Conexões de rede (apenas HTTPS)
Para obter a previsão do tempo e permitir a busca de municípios brasileiros, o aplicativo faz requisições **exclusivamente via HTTPS** aos seguintes serviços públicos:
- **CPTEC/INPE** (`https://servicos.cptec.inpe.br/`) — lista de municípios e previsão de 7 dias por código de cidade.
- **Open-Meteo** (`https://api.open-meteo.com/` e `https://geocoding-api.open-meteo.com/`) — previsão multi-modelo e geocodificação das cidades pesquisadas/escolhidas pelo usuário.

Apenas os parâmetros necessários à consulta meteorológica (código/nome do município ou coordenadas geográficas *da cidade escolhida*, nunca a localização do aparelho) são enviados.

### 3. Permissões do Android
- `INTERNET`: consultar previsões do tempo e buscar municípios.
- `ACCESS_NETWORK_STATE`: verificar disponibilidade de rede antes de agendar/executar atualizações em segundo plano.

### 4. Backup e exclusão de dados
As listas de cidades e o intervalo de atualização podem ser restaurados pelo backup padrão do Android. O usuário pode apagar todos os dados a qualquer momento limpando o armazenamento do aplicativo ou desinstalando-o.

### 5. Contato
Dúvidas ou solicitações relacionadas à privacidade podem ser enviadas abrindo uma issue em:  
https://github.com/pitinga/widget-weather-mobile/issues

---

## Privacy Policy Summary (EN)
**Rota Clima RS** (`br.com.pitinga.widgetweather`) does **not** collect, track, sell, or share any personal data. There are no accounts, ads, analytics SDKs, or device GPS access. City lists and sync preferences are stored locally in Android `SharedPreferences` (forecast cache is excluded from backup). The app only sends HTTPS requests to public weather APIs (**CPTEC/INPE** and **Open-Meteo**) using the cities selected by the user. Contact: https://github.com/pitinga/widget-weather-mobile/issues.
