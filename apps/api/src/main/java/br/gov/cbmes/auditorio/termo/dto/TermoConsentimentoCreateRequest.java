package br.gov.cbmes.auditorio.termo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para CRIAÇÃO e ATUALIZAÇÃO de Termo de Consentimento (ADMIN).
 *
 * Usado por:
 * - POST /api/admin/termos-consentimento
 * - PUT  /api/admin/termos-consentimento/{id}
 *
 * Observações de arquitetura:
 * - NÃO possui campo "ativo": ativação é uma ação explícita (endpoint próprio)
 * - NÃO possui datas: controladas exclusivamente pelo backend
 */
public record TermoConsentimentoCreateRequest(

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
