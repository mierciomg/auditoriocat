package br.gov.cbmes.auditorio.reservas.checklist.template.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TipoRespostaChecklist {

    // ⚠️ ESTES NOMES PRECISAM BATER 1:1 COM O CHECK DO ORACLE
    TEXTO("TEXTO"),
    SIM_NAO("SIM_NAO"),
    MULTIPLA_ESCOLHA("MULTIPLA_ESCOLHA");

    private final String json;

    TipoRespostaChecklist(String json) {
        this.json = json;
    }

    /**
     * Valor serializado para JSON (frontend)
     */
    @JsonValue
    public String toJson() {
        return json;
    }

    /**
     * Aceita aliases vindos do front e normaliza
     * para os valores aceitos pelo banco.
     */
    @JsonCreator
    public static TipoRespostaChecklist fromJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String x = value.trim().toUpperCase()
                .replace("-", "_")
                .replace(" ", "_")
                // remove acentos para não virar SIM_NÃO
                .replace("Ã", "A").replace("Á", "A").replace("À", "A").replace("Â", "A")
                .replace("É", "E").replace("Ê", "E")
                .replace("Í", "I")
                .replace("Ó", "O").replace("Ô", "O").replace("Õ", "O")
                .replace("Ú", "U")
                .replace("Ç", "C");

        return switch (x) {
            // TEXTO
            case "TEXT", "TEXTO", "CAMPO_TEXTO", "INPUT" -> TEXTO;

            // SIM / NÃO (radio simples)
            case "SIM_NAO", "SIMNAO", "YES_NO", "RADIO", "RADIOBUTTON", "RADIO_BUTTON",
                    "UNICA_ESCOLHA", "SINGLE_CHOICE" -> SIM_NAO;

            // MULTIPLA ESCOLHA (checkbox)
            case "MULTIPLA_ESCOLHA", "MULTIPLAS_ESCOLHAS", "MULTIPLA", "MULTI",
                    "CHECKBOX", "CHECK_BOX", "CHECK_BOXES", "MULTIPLE", "MULTIPLE_CHOICE"
                    -> MULTIPLA_ESCOLHA;

            default -> throw new IllegalArgumentException(
                    "TipoRespostaChecklist inválido: " + value
            );
        };
    }
}
