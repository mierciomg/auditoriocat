package br.gov.cbmes.auditorio.reservas.dto.publico;

import java.util.List;

public record ChecklistFormResponse(
        String token,
        boolean permitido,
        String motivo,
        boolean preenchido,
        ReservaResumoPublico reserva,
        List<ChecklistPergunta> perguntas
) {}
