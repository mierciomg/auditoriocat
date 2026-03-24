package br.gov.cbmes.auditorio.admin.configuracao;

public record EmailConfigResponse(
        boolean enabled,
        String from,
        String host,
        Integer port,
        String username,
        boolean passwordConfigured,
        String sslTrust
) {
}
