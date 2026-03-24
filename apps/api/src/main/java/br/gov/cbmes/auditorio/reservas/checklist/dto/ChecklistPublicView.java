package br.gov.cbmes.auditorio.reservas.checklist.dto;

import java.util.List;

public record ChecklistPublicView(
        Long reservaId,
        String tipoSolicitacao,
        String responsavel,
        String email,
        String finalidade,
        String dataEvento,
        String dataFim,
        String periodo,
        String tipoChecklist,     // "CHECKIN" | "CHECKOUT"
        boolean permitidoHoje,    // janela.permitido()
        boolean jaRespondido,     // realizadoEm != null
        String motivoBloqueio,    // janela.motivo()
        List<ChecklistQuestionView> perguntas
) {}
