package br.gov.cbmes.auditorio.reservas.checklist.template.dto;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;

public record ChecklistAtivoResponse(
        TipoChecklist tipoChecklist,
        Long templateId,
        String titulo,
        String descricao
) {}
