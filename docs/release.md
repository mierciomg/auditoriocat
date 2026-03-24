# Processo de Release

## Objetivo

Padronizar a entrega de versões para implantação pelo setor de TI.

## Convenção de versão

Usar tags Git no formato `vX.Y.Z`.

Exemplos:

- `v0.1.0`: primeira entrega operacional
- `v0.1.1`: correção sem quebra
- `v0.2.0`: nova funcionalidade sem quebra

## Fluxo recomendado

1. Validar o estado do repositório.
2. Confirmar se `deploy/.env.example` e `deploy/README.md` refletem a versão atual.
3. Fazer commit das alterações aprovadas.
4. Criar a tag da entrega.
5. Publicar a tag no GitHub.
6. Orientar a TI a implantar a tag específica.

## Comandos úteis

```powershell
git status
git add .
git commit -m "chore: prepara release v0.1.0"
git tag v0.1.0
git push origin main
git push origin v0.1.0
```

## Validação após publicação

- confirmar execução do workflow de build de containers no GitHub
- confirmar que a TI implantou a tag correta
- validar o endpoint `/api/actuator/health` após a subida
