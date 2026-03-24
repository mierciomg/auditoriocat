package br.gov.cbmes.auditorio.reservas.dto;

import jakarta.validation.constraints.NotBlank;

public record DecisaoRequest(

        @NotBlank(message = "Justificativa é obrigatória")
        String justificativa
) {}
