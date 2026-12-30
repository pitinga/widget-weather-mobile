# Changelog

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
