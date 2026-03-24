package br.gov.cbmes.auditorio.reservas.dto.publico;

import java.util.List;

public record ChecklistPergunta(
        String key,
        String texto,
        String tipoResposta,
        boolean obrigatoria,
        List<ChecklistOpcao> opcoes,
        String valor // pode ser null (ex: quando ainda não preenchido)
) {}
