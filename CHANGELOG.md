# Changelog

## [0.2.1] - 2026-12-30
### Changed
- Espaçamento horizontal ampliado dentro e entre os cards (`8dp` padding lateral, `2.5dp` margem horizontal, `5dp` padding externo), equilíbrio vertical ajustado e **nomes das cidades maiores** (`10.8sp`).
- Toque no widget agora exibe confirmação rápida (`Toast`: `"Atualizando previsão..."`).
- **AGP atualizado para `8.6.1`** (suporte nativo a `compileSdk = 35`, sem aviso de compatibilidade).
- **CI atualizado para versões LTS/Node 24:** `JDK 21` (Temurin), `actions/checkout@v6`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6` e `actions/upload-artifact@v7` (`archive: false` para download direto do `.apk` sem `.zip`).

## [0.2.0] - 2026-12-30
### Added
- **Multi-fonte ponderada:** **CPTEC/INPE** (`servicos.cptec.inpe.br/XML/cidade/7dias/{id}/previsao.xml`) como fonte **principal (peso 60%)** para todas as 14 cidades do RS + consenso **Open-Meteo multi-modelo (`ECMWF`, `GFS`, `ICON`)** como fonte **auxiliar (peso 40%)** para ajuste fino de temperatura e `%` de chuva.
- Fallback automático para Open-Meteo multi-modelo caso o CPTEC esteja indisponível ou sem a data desejada.
- `CptecParser` e testes unitários (`CptecParserTest` + testes de ponderação e média multi-modelo em `WeatherParserTest`).
- Suporte a assinatura persistente opcional via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) para permitir atualizar o APK por cima sem desinstalar.

### Changed
- Espaçamento interno e externo otimizados (`3dp` root, `1dp` card margin), ícones ampliados (`21sp`), temperaturas em destaque (`12sp` branco puro) e legenda inferior exibindo fontes ativas (`CPTEC 60% + ECMWF/GFS/ICON 40%`).

## [0.1.1] - 2026-12-30
### Changed
- Cards da grade 2×7 agora preenchem a altura da linha (`match_parent`) eliminando os espaços vazios verticais no Motorola Edge 30.
- Fontes e ícones ampliados para melhor leitura; `tv_city_name` ajustado para evitar corte em nomes longos (`9. São Francisco de Paula`).
- Legenda inferior agora exibe discretamente as datas da previsão (`Sáb dd/MM • Dom dd/MM • Open-Meteo`).

## [0.1.0] - 2026-12-30
### Added
- Estrutura Android nativa (`app/`): Kotlin 1.9.24, Gradle 8.8, AGP 8.5.2, `minSdk 26`, `targetSdk 35`.
- `WeatherParser` com resolução automática de sábado/domingo, classificação de faixa térmica e mapeamento de códigos WMO.
- `WeatherRepository` com requisição única em lote à Open-Meteo e cache local.
- `WeatherWorker` (`WorkManager`) para sincronização periódica e sob demanda.
- `WeatherWidgetProvider` (`AppWidgetProvider` + `RemoteViews`) renderizando grade 2 × 7 com bordas dinâmicas verde/amarelo/vermelho e toque para atualizar.
- `MainActivity` com prévia ao vivo e botão **Fixar Widget**.
- Testes unitários JUnit (`WeatherParserTest`) e workflow CI (`.github/workflows/android-apk.yml`).
