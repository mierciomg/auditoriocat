package br.gov.cbmes.auditorio.reservas.dto;

import java.util.List;

public record ReservaPageResponse(
        List<ReservaResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
