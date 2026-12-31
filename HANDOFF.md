# Handoff

## Checkpoint atual
- **Data UTC:** 2026-12-31
- **Branch:** `main`
- **Commit de referência:** `e7fe281` (`v0.7.4`, validada visualmente no aparelho nos prints do seletor de widgets)
- **Objetivo autorizado:** Eliminar o aviso `Out-of-date Gradle version` no GitHub Actions atualizando o Gradle do CI de `8.8` para `8.14.9`.

## Mudanças realizadas
- `.github/workflows/android-apk.yml`: `gradle-version: '8.8' → '8.14.9'`.
- `CHANGELOG.md` e `HANDOFF.md` atualizados.

## Testes e evidências
- Prévias `4 × 3` e ícone adaptativo (`v0.7.4`): **validadas visualmente** nos prints enviados pelo usuário no Motorola Edge 30.
- Verificação do workflow GitHub Actions com Gradle `8.14.9`: em execução após push.

## Próximo passo
Confirmar 0 avisos/annotations no workflow do GitHub Actions com Gradle `8.14.9`.
