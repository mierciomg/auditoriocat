package br.gov.cbmes.auditorio.reservas.dto.publico;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record ChecklistSubmitRequest(
        @NotBlank String token,
        @NotBlank String preenchidoPor,
        @NotBlank String email,
        @NotNull Map<String, Object> respostas
) {}
