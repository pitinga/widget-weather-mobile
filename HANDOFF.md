# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-30
- **Branch:** `main`
- **Commit de referência:** `ae68cba` (`v0.2.1`)
- **Objetivo autorizado:** Renomear `Morungava (Gravataí)` para `Gravataí`, aumentar fonte do nome das cidades, implementar seleção/gerenciamento de cidades usando **CPTEC/INPE** como referência e configurar assinatura persistente direto nos GitHub Secrets para eliminar necessidade de desinstalar em updates futuros (`v0.3.0`).

## Mudanças realizadas (`v0.3.0`)
- **GitHub Actions Secrets configurados:** `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD` cadastrados com keystore RSA-2048 persistente (nenhum segredo no Git).
- `model/City.kt`: cidade #2 alterada de `Morungava (Gravataí)` para `Gravataí` (`-29.9422, -50.9928`, CPTEC ID `2179`).
- `res/layout/widget_city_card.xml`: fonte do nome das cidades ampliada para **`11.6sp` branco puro em negrito**.
- `data/CptecParser.kt`: adicionados `buildCitySearchUrl` (normaliza acentos/espaços) e `parseCityListXml`.
- `data/CityStore.kt`: persistência da lista ordenada de cidades em `SharedPreferences`.
- `data/CitySearchRepository.kt`: busca no CPTEC (`listaCidades`) + geocodificação automática via Open-Meteo Geocoding API.
- `ui/CitiesActivity.kt` + layouts (`activity_cities.xml`, `item_city_search_result.xml`, `item_city_manage.xml`) + `activity_main.xml` (botão **Cidades**) + `AndroidManifest.xml`.
- `data/WeatherRepository.kt`, `widget/WeatherWidgetProvider.kt` e `ui/MainActivity.kt` integrados ao `CityStore`.
- `app/build.gradle.kts`: `versionCode = 5`, `versionName = "0.3.0"`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- `gradle testDebugUnitTest assembleDebug --no-daemon`: **BUILD SUCCESSFUL** em 50s, **0 warnings**.
- JUnit: **16 testes (`CptecParserTest`: 5, `WeatherParserTest`: 11), 0 falhas, 0 erros, 0 ignorados**.
- `gh secret list`: 4/4 secrets configurados com sucesso em `2026-12-30T19:34Z`.
- Teste visual e fluxo de busca de cidades no aparelho físico Motorola Edge 30 (`v0.3.0`): **NOT RUN**.

## Próximo passo
Validar o run do GitHub Actions da `v0.3.0`, desinstalar a `v0.2.1` **uma última vez** para entrar na chave persistente, instalar a `v0.3.0` e testar a busca de cidades pelo botão **Cidades**.
