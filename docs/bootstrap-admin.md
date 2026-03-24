# Bootstrap do Primeiro Administrador

## Objetivo

Criar o primeiro usuario administrador sem manter credenciais padrao no repositorio.

## Politica adotada

- o banco cria perfis e estrutura automaticamente
- o usuario administrador inicial nao e criado por migration
- a equipe responsavel pelo ambiente deve criar o primeiro admin manualmente

## Passo 1: gerar hash BCrypt da senha escolhida

O projeto possui a classe utilitaria:

- `apps/api/src/main/java/br/gov/cbmes/auditorio/tools/GerarSenhaBCrypt.java`

Ela recebe a senha como argumento e imprime o hash BCrypt correspondente.
Se preferir, a TI pode usar qualquer gerador BCrypt confiavel adotado internamente.

## Passo 2: inserir o primeiro administrador no Oracle

Substitua `SEU_HASH_BCRYPT_AQUI` pelo hash gerado no passo anterior:

```sql
INSERT INTO TB_USUARIO (
  ID,
  NOME,
  EMAIL,
  TELEFONE,
  LOGIN,
  SENHA_HASH,
  ATIVO,
  PRIMEIRO_ACESSO,
  PERFIL_ID,
  CREATED_AT
) VALUES (
  SEQ_USUARIO.NEXTVAL,
  'Administrador',
  'admin@quartel.local',
  NULL,
  'admin',
  'SEU_HASH_BCRYPT_AQUI',
  'S',
  'S',
  (SELECT ID FROM TB_PERFIL WHERE NOME = 'ADMIN'),
  SYSTIMESTAMP
);

COMMIT;
```

## Passo 3: primeiro acesso

- entrar com o login criado
- trocar a senha no primeiro acesso
- cadastrar os demais usuarios administrativos conforme a operacao
