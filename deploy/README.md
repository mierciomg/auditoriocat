# Deploy Containerizado

## Objetivo

Este diretório concentra os arquivos de implantação da aplicação em containers. O cenário padrão sobe:

- `db`: Oracle XE
- `api`: backend Spring Boot
- `web`: frontend Angular servido por Nginx

## Pré-requisitos

- Docker Engine
- Docker Compose Plugin
- acesso do servidor às imagens Docker necessárias

## Arquivos principais

- `docker-compose.yml`: orquestração principal da aplicação
- `.env.example`: modelo de configuração
- `.env`: configuração efetiva do ambiente, não versionada
- `../infra/oracle/docker-compose.oracle.yml`: compose auxiliar para uso isolado do Oracle, se necessário

## Configuração

1. Copie `deploy/.env.example` para `deploy/.env`.
2. Ajuste obrigatoriamente:
   - `APP_JWT_SECRET`
   - `APP_PORTAL_BASE_URL`
   - `APP_BACKEND_BASE_URL`
   - `ORACLE_PASSWORD`
   - `ORACLE_APP_USER`
   - `ORACLE_APP_PASSWORD`
3. Ajuste SMTP apenas se o envio de e-mail for necessário.
4. Mantenha `ORACLE_DATABASE=XEPDB1` para a conexão da aplicação com o Oracle XE padrão.
5. Após a primeira subida do banco, crie o primeiro administrador conforme `../docs/bootstrap-admin.md`.

## Subida do ambiente

No diretório `deploy`:

```powershell
docker compose up -d --build
```

Para verificar o estado dos serviços:

```powershell
docker compose ps
docker compose logs -f api
docker compose logs -f web
```

Para desligar o ambiente:

```powershell
docker compose down
```

## Endpoints

- Frontend: `http://localhost`
- API via proxy reverso: `http://localhost/api`
- Healthcheck da API: `http://localhost/api/actuator/health`

## Persistência

- Banco Oracle: volume `auditorio_oracle_data`
- Uploads da aplicação: volume `auditorio_uploads`

## Atualização de versão

Fluxo recomendado:

1. Fazer checkout da tag ou branch aprovada para implantação.
2. Revisar `deploy/.env`.
3. Executar `docker compose up -d --build`.
4. Validar `docker compose ps` e o endpoint de healthcheck.

## Produção com Oracle externo

Se a TI optar por usar um Oracle já existente no ambiente:

- remover ou desabilitar o serviço `db` no compose
- apontar `SPRING_DATASOURCE_URL` e `SPRING_FLYWAY_URL` para o banco externo
- preservar o volume `auditorio_uploads` para anexos e uploads da aplicação

## Segurança operacional

- não publicar `deploy/.env` no repositório
- substituir todos os segredos de exemplo antes da implantação
- restringir a exposição da porta `80` conforme a política de rede do ambiente
