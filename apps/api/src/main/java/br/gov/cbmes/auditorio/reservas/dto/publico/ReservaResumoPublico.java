package br.gov.cbmes.auditorio.reservas.dto.publico;

public record ReservaResumoPublico(
        Long id,
        String tipoSolicitacao,
        String status,
        String instituicao,
        String responsavel,
        String email,
        String telefone,
        String finalidade,
        String dataEvento,
        String periodo
) {}
