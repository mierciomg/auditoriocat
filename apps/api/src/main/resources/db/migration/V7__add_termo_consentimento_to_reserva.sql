ALTER TABLE TB_RESERVA ADD (
  TERMO_ID        NUMBER(19),
  TERMO_VERSAO    VARCHAR2(50),
  TERMO_ACEITO_EM TIMESTAMP
);

-- Para não quebrar bases já com dados:
-- 1) Preenche temporariamente com valores coerentes usando o termo ativo (mais recente)
-- 2) Depois torna NOT NULL

DECLARE
  v_termo_id NUMBER(19);
  v_versao   VARCHAR2(50);
BEGIN
  SELECT ID, VERSAO
    INTO v_termo_id, v_versao
    FROM (
      SELECT ID, VERSAO
      FROM TERMO_CONSENTIMENTO
      WHERE ATIVO = 1
      ORDER BY CRIADO_EM DESC
    )
   WHERE ROWNUM = 1;

  UPDATE TB_RESERVA
     SET TERMO_ID = v_termo_id,
         TERMO_VERSAO = v_versao,
         TERMO_ACEITO_EM = SYSTIMESTAMP
   WHERE TERMO_ID IS NULL;
EXCEPTION
  WHEN NO_DATA_FOUND THEN
    -- se ainda não existir termo ativo, não força update
    NULL;
END;
/

ALTER TABLE TB_RESERVA MODIFY (
  TERMO_ID        NOT NULL,
  TERMO_VERSAO    NOT NULL,
  TERMO_ACEITO_EM NOT NULL
);
