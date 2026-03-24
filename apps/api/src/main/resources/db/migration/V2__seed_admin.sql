-- Garante perfil ADMIN, mas nao cria usuario administrador automaticamente.
-- Em repositorio publico, o primeiro admin deve ser provisionado manualmente
-- pela equipe responsavel pelo ambiente.
MERGE INTO TB_PERFIL p
USING (SELECT 'ADMIN' AS NOME FROM dual) src
ON (p.NOME = src.NOME)
WHEN NOT MATCHED THEN
  INSERT (ID, NOME, DESCRICAO, ATIVO, CREATED_AT)
  VALUES (SEQ_PERFIL.NEXTVAL, 'ADMIN', 'Administrador do sistema', 'S', SYSTIMESTAMP);

COMMIT;
