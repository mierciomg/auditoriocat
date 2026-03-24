package br.gov.cbmes.auditorio.termo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para ATUALIZAÇÃO de Termo de Consentimento (ADMIN).
 *
 * Usado por:
 * - PUT /api/admin/termos-consentimento/{id}
 *
 * Regras de arquitetura:
 * - NÃO permite alterar status "ativo"
 * - NÃO permite alterar datas
 * - Atualiza apenas conteúdo, título e versão
 */
public record TermoConsentimentoUpdateRequest(

        @NotBlank(message = "Título é obrigatório.")
        @Size(max = 255, message = "Título deve ter no máximo 255 caracteres.")
        String titulo,

        @NotBlank(message = "Conteúdo do termo é obrigatório.")
        String conteudo,

        @NotBlank(message = "Versão é obrigatória.")
        @Size(max = 50, message = "Versão deve ter no máximo 50 caracteres.")
        String versao
) {
}
