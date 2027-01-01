# Política de Privacidade — Rota Clima RS

**Última atualização:** 1 de janeiro de 2027  
**Desenvolvedor:** pitinga (`br.com.pitinga.widgetweather`)

## Resumo (PT-BR)
O aplicativo **Rota Clima RS** não coleta, não armazena em servidores próprios, não vende e não compartilha nenhum dado pessoal com terceiros.

### 1. Dados armazenados localmente no dispositivo
Todas as preferências do usuário ficam salvas exclusivamente no aparelho (via `SharedPreferences` e cache local):
- Listas de cidades selecionadas e sua ordem (`cities_prefs.xml`).
- Intervalo de atualização automática escolhido (`weather_sync_prefs.xml`).
- Preferências do planejador de rotas: 4 cidades âncora, origem/destino, cidades bloqueadas e critérios climáticos (`route_config_prefs.xml`).
- Cache local da última previsão meteorológica (`weather_cache.xml`), excluído do backup em nuvem do Android.
- Cache local de geometria de rotas (`cacheDir/route_geometry_cache/`, TTL de 7 dias) e imagem temporária de exportação PNG (`cacheDir/shared_routes/`), ambos fora do backup em nuvem.

Não há criação de conta, login, anúncios, rastreadores (trackers), SDKs de analytics nem coleta de localização GPS do dispositivo.

### 2. Conexões de rede (apenas HTTPS)
Para obter a previsão do tempo, permitir a busca de municípios brasileiros e exibir/traçar rotas rodoviárias sob ação do usuário, o aplicativo faz requisições **exclusivamente via HTTPS** aos seguintes serviços públicos:
- **CPTEC/INPE** (`https://servicos.cptec.inpe.br/`) — lista de municípios e previsão de 7 dias por código de cidade.
- **Open-Meteo** (`https://api.open-meteo.com/` e `https://geocoding-api.open-meteo.com/`) — previsão multi-modelo e geocodificação das cidades pesquisadas/escolhidas pelo usuário.
- **OpenFreeMap** (`https://tiles.openfreemap.org/`) — tiles vetoriais do mapa interativo exibido na tela de rotas (licença/atribuição `© OpenStreetMap • OpenFreeMap`).
- **Valhalla / FOSSGIS** (`https://valhalla1.openstreetmap.de/`) e **OSRM** (`https://router.project-osrm.org/`) — cálculo sob demanda do traçado rodoviário entre as cidades escolhidas pelo usuário (nunca em segundo plano).

Apenas os parâmetros necessários à consulta meteorológica ou de rota (código/nome do município ou coordenadas geográficas *da cidade escolhida*, nunca a localização do aparelho) são enviados.

### 3. Permissões do Android
- `INTERNET`: consultar previsões do tempo, buscar municípios, carregar tiles do mapa e calcular traçado rodoviário.
- `ACCESS_NETWORK_STATE`: verificar disponibilidade de rede antes de agendar/executar atualizações em segundo plano.

### 4. Backup e exclusão de dados
As listas de cidades, preferências de rota e o intervalo de atualização podem ser restaurados pelo backup padrão do Android. O usuário pode apagar todos os dados a qualquer momento limpando o armazenamento do aplicativo ou desinstalando-o.

### 5. Contato
Dúvidas ou solicitações relacionadas à privacidade podem ser enviadas abrindo uma issue em:  
https://github.com/pitinga/widget-weather-mobile/issues

---

## Privacy Policy Summary (EN)
**Rota Clima RS** (`br.com.pitinga.widgetweather`) does **not** collect, track, sell, or share any personal data. There are no accounts, ads, analytics SDKs, or device GPS access. City lists, sync preferences, and route-planner configurations are stored locally in Android `SharedPreferences` (forecast cache, road-geometry cache, and temporary shared PNG exports are excluded from backup). The app only sends HTTPS requests to public weather, map-tile, and routing services (**CPTEC/INPE**, **Open-Meteo**, **OpenFreeMap**, **Valhalla/FOSSGIS**, and **OSRM**) using the cities selected by the user. Contact: https://github.com/pitinga/widget-weather-mobile/issues.
