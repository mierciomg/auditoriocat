-- =========================================================
-- V15__perfis_usuarios.sql (Oracle XE 21c)
-- Cria/garante os 4 perfis necessários e ajusta legado (OPERADOR)
-- Perfis oficiais:
--  - ADMIN
--  - TRATA_INTERNA
--  - TRATA_EXTERNA
--  - TRATA_AMBAS
-- =========================================================

-- 1) Garante os perfis (UPSERT por NOME)

MERGE INTO TB_PERFIL p
USING (SELECT 'ADMIN' AS NOME, 'Administrador do sistema' AS DESCRICAO FROM dual) src
ON (p.NOME = src.NOME)
WHEN MATCHED THEN
  UPDATE SET p.DESCRICAO = src.DESCRICAO,
             p.ATIVO = 'S',
             p.UPDATED_AT = SYSTIMESTAMP
WHEN NOT MATCHED THEN
  INSERT (ID, NOME, DESCRICAO, ATIVO, CREATED_AT)
  VALUES (SEQ_PERFIL.NEXTVAL, src.NOME, src.DESCRICAO, 'S', SYSTIMESTAMP);

MERGE INTO TB_PERFIL p
USING (SELECT 'TRATA_INTERNA' AS NOME, 'Pode tratar solicitações do tipo INTERNA' AS DESCRICAO FROM dual) src
ON (p.NOME = src.NOME)
WHEN MATCHED THEN
  UPDATE SET p.DESCRICAO = src.DESCRICAO,
             p.ATIVO = 'S',
             p.UPDATED_AT = SYSTIMESTAMP
WHEN NOT MATCHED THEN
  INSERT (ID, NOME, DESCRICAO, ATIVO, CREATED_AT)
  VALUES (SEQ_PERFIL.NEXTVAL, src.NOME, src.DESCRICAO, 'S', SYSTIMESTAMP);

MERGE INTO TB_PERFIL p
USING (SELECT 'TRATA_EXTERNA' AS NOME, 'Pode tratar solicitações do tipo EXTERNA' AS DESCRICAO FROM dual) src
ON (p.NOME = src.NOME)
WHEN MATCHED THEN
  UPDATE SET p.DESCRICAO = src.DESCRICAO,
             p.ATIVO = 'S',
             p.UPDATED_AT = SYSTIMESTAMP
WHEN NOT MATCHED THEN
  INSERT (ID, NOME, DESCRICAO, ATIVO, CREATED_AT)
  VALUES (SEQ_PERFIL.NEXTVAL, src.NOME, src.DESCRICAO, 'S', SYSTIMESTAMP);

MERGE INTO TB_PERFIL p
USING (SELECT 'TRATA_AMBAS' AS NOME, 'Pode tratar solicitações INTERNAS e EXTERNAS' AS DESCRICAO FROM dual) src
ON (p.NOME = src.NOME)
WHEN MATCHED THEN
  UPDATE SET p.DESCRICAO = src.DESCRICAO,
             p.ATIVO = 'S',
             p.UPDATED_AT = SYSTIMESTAMP
WHEN NOT MATCHED THEN
  INSERT (ID, NOME, DESCRICAO, ATIVO, CREATED_AT)
  VALUES (SEQ_PERFIL.NEXTVAL, src.NOME, src.DESCRICAO, 'S', SYSTIMESTAMP);

-- 2) Se existir perfil legado "OPERADOR", migra usuários dele para TRATA_AMBAS
-- (isso mantém o sistema funcionando e não deixa usuários "órfãos")
DECLARE
  v_id_operador     NUMBER(19);
  v_id_trata_ambas  NUMBER(19);
BEGIN
  -- Se por algum motivo TRATA_AMBAS não existir, não faz nada (defensivo)
  BEGIN
    SELECT id INTO v_id_trata_ambas
      FROM TB_PERFIL
     WHERE NOME = 'TRATA_AMBAS';
  EXCEPTION
    WHEN NO_DATA_FOUND THEN
      RETURN;
  END;

  BEGIN
    SELECT id INTO v_id_operador
      FROM TB_PERFIL
     WHERE NOME = 'OPERADOR';

    -- Atualiza usuários OPERADOR -> TRATA_AMBAS
    UPDATE TB_USUARIO
       SET PERFIL_ID = v_id_trata_ambas,
           UPDATED_AT = SYSTIMESTAMP
     WHERE PERFIL_ID = v_id_operador;

    -- Opcional: desativa o perfil OPERADOR (mantém histórico)
    UPDATE TB_PERFIL
       SET ATIVO = 'N',
           UPDATED_AT = SYSTIMESTAMP
     WHERE ID = v_id_operador;

  EXCEPTION
    WHEN NO_DATA_FOUND THEN
      NULL; -- não existe OPERADOR, ok
  END;
END;
/

COMMIT;
