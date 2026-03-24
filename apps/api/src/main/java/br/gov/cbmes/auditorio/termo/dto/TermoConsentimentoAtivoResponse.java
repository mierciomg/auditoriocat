package br.gov.cbmes.auditorio.termo.dto;

public record TermoConsentimentoAtivoResponse(
        Long id,
        String titulo,
        String conteudo,
        String versao
) {}
