package br.gov.cbmes.auditorio.admin.checklists.dto;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;

import java.util.Map;

public record ChecklistAdminView(
        TipoChecklist tipo,
        Long reservaId,
        String responsavel,
        String email,
        String finalidade,
        String dataEvento,
        String periodo,
        String realizadoEm,
        String realizadoPor,
        String respostasJson,
        Map<String, String> perguntasMap // ✅ "Q_3" -> "TEXTO OBRIGATORIO"
) {}
