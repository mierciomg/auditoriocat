package br.gov.cbmes.auditorio.reservas.checklist.dto;

import java.util.List;

public record ChecklistQuestionView(
        String key,            // ex: "Q_123"
        String label,          // texto da pergunta
        String type,           // "RADIO" | "TEXT" | etc (3º String que o service passa)
        boolean required,
        List<String> options   // opções simples vindas do service/front
) {
}
