-- V8__add_anexo_fields_tb_reserva.sql
-- Adiciona colunas para suporte a anexo (nome, path e content-type)

ALTER TABLE TB_RESERVA ADD (
  ANEXO_NOME          VARCHAR2(255),
  ANEXO_PATH          VARCHAR2(1000),
  ANEXO_CONTENT_TYPE  VARCHAR2(120)
);
