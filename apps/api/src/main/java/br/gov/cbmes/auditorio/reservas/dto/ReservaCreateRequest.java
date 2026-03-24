package br.gov.cbmes.auditorio.reservas.dto;

import br.gov.cbmes.auditorio.reservas.Periodo;
import br.gov.cbmes.auditorio.reservas.TipoSolicitacao;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ReservaCreateRequest(
        @NotNull TipoSolicitacao tipoSolicitacao,

        @NotBlank String instituicao,
        @NotBlank String responsavel,

        @NotBlank @Email String email,
        @NotBlank String telefone,

        @NotNull LocalDate dataEvento,
        LocalDate dataFim,

        @NotNull Periodo periodo,

        @NotBlank String finalidade,
        String observacoes,

        // =========================
        // TERMO DE CONSENTIMENTO
        // =========================
        @NotNull Long termoId,
        @NotNull Boolean aceiteTermo
) {
    // Garante que veio explicitamente TRUE
    @AssertTrue(message = "É necessário concordar com o Termo de Consentimento para enviar a solicitação.")
    public boolean isAceiteTermoValido() {
        return Boolean.TRUE.equals(aceiteTermo);
    }
}
