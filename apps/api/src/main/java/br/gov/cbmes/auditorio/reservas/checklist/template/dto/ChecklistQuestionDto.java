package br.gov.cbmes.auditorio.reservas.checklist.template.dto;

import java.util.List;

public record ChecklistQuestionDto(
        Long id,
        String texto,
        String tipoResposta,
        String obrigatoria, // 'S'/'N'
        Integer ordem,
        String ativo,       // 'S'/'N'
        List<String> opcoes // se você implementar opções em tabela separada
) {}
