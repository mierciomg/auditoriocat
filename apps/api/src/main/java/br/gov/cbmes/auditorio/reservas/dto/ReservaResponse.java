package br.gov.cbmes.auditorio.reservas.dto;

import br.gov.cbmes.auditorio.reservas.StatusReserva;
import br.gov.cbmes.auditorio.reservas.TipoSolicitacao;

import java.time.LocalDate;

public record ReservaResponse(
        Long id,
        TipoSolicitacao tipoSolicitacao,
        StatusReserva status,
        String instituicao,
        String responsavel,
        String email,
        String telefone,
        String finalidade,
        LocalDate dataEvento,
        LocalDate dataFim,
        String periodo,
        String observacoes,

        // =========================
        // ANEXO
        // =========================
        String anexoUrl,
        String anexoNome,

        // =========================
        // CHECK-IN / CHECK-OUT
        // =========================
        String checkinUrl,
        String checkoutUrl
) {}
