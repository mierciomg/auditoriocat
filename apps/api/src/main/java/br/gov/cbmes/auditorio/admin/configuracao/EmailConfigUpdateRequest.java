package br.gov.cbmes.auditorio.admin.configuracao;

public record EmailConfigUpdateRequest(
        Boolean enabled,
        String from,
        String host,
        Integer port,
        String username,
        String password,
        String sslTrust
) {
}
