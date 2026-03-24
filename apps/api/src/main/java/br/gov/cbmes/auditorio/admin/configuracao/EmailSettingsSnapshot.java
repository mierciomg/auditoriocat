package br.gov.cbmes.auditorio.admin.configuracao;

public record EmailSettingsSnapshot(
        boolean enabled,
        String from,
        String host,
        int port,
        String username,
        String password,
        String sslTrust
) {
}
