package br.gov.cbmes.auditorio.reservas.template.checklist.dto;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoRespostaChecklist;
import jakarta.validation.constraints.*;

import java.util.List;

public final class PublicChecklistDtos {

    private PublicChecklistDtos() {}

    // =========================
    // RESPONSE DO FORMULÁRIO
    // =========================

    public record FormResponse(
            Long reservaId,
            TipoChecklist tipoChecklist,
            Long templateId,
            String titulo,
            String descricao,
            List<PerguntaResponse> perguntas
    ) {}

    public record PerguntaResponse(
            Long id,
            String texto,
            String dica,
            TipoRespostaChecklist tipoResposta,
            String obrigatoria, // "S"/"N"
            Integer ordem,
            List<OpcaoResponse> opcoes
    ) {}

    public record OpcaoResponse(
            Long id,
            String texto,
            String valor,
            Integer ordem
    ) {}

    // =========================
    // REQUEST DE RESPOSTAS
    // =========================

    public record SubmitRequest(
            @NotEmpty List<RespostaRequest> respostas
    ) {}

    public record RespostaRequest(
            @NotNull Long perguntaId,

            // Para perguntas abertas (texto/numérico/data etc)
            String respostaTexto,

            // Para seleção (single/multi) — envie ids das opções marcadas
            List<Long> opcaoIds
    ) {}
}
