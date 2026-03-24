package br.gov.cbmes.auditorio.reservas.checklist.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

public record ChecklistSubmitRequest(
        @NotBlank @Email String email,     // quem está respondendo
        String preenchidoPor,              // nome/identificação (pode vir do front)
        OffsetDateTime now,                // timestamp (alinhado ao service)
        @NotBlank String respostasJson      // JSON do front (string)
) {
    public ChecklistSubmitRequest {
        // fallback: se o front não enviar, o back assume
        if (now == null) {
            now = OffsetDateTime.now();
        }

        // fallback: se não vier preenchidoPor, usa o email
        if (preenchidoPor == null || preenchidoPor.isBlank()) {
            preenchidoPor = email;
        }
    }
}
