# Auditorio CAT/CBMES

Repositório de entrega da aplicação de agendamento do auditório, preparado para implantação containerizada pelo setor de TI.

## Estrutura

- `apps/api`: backend Spring Boot
- `apps/web`: frontend Angular servido por Nginx
- `deploy`: arquivos de implantação com Docker Compose
- `infra`: utilitários de infraestrutura e compose auxiliar do Oracle

## Implantação recomendada

O fluxo principal de implantação está em `deploy/README.md`.
O processo de versionamento e publicação está em `docs/release.md`.
O provisionamento seguro do primeiro administrador está em `docs/bootstrap-admin.md`.

Resumo operacional:

1. Clonar o repositório no servidor.
2. Copiar `deploy/.env.example` para `deploy/.env`.
3. Ajustar variáveis da aplicação, banco e SMTP.
4. Subir os containers com `docker compose up -d --build` dentro de `deploy/`.

## Serviços publicados

- `web`: frontend Angular exposto na porta `80`
- `api`: backend Spring Boot acessado pelo proxy Nginx em `/api`
- `db`: Oracle XE em container, com volume persistente

## Persistência

- Banco Oracle: volume `auditorio_oracle_data`
- Uploads da aplicação: volume `auditorio_uploads`

## Versionamento de entrega

As entregas oficiais devem ser marcadas com tag Git semântica:

- `v0.1.0`: primeira entrega utilizável
- `v0.1.1`: correção compatível
- `v0.2.0`: nova funcionalidade compatível

Isso permite ao setor de TI identificar exatamente qual versão foi implantada no servidor.

## Observações operacionais

- `deploy/.env` não deve ser versionado.
- Logs locais e arquivos temporários de apoio ao deploy não devem ser publicados no repositório.
- Se o ambiente de produção usar um Oracle externo, o `docker-compose` pode ser ajustado para apontar para esse banco e desabilitar o serviço `db`.
- O repositório possui um workflow de CI em `.github/workflows/container-build.yml` para validar o build das imagens da API e do frontend.
