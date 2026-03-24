package br.gov.cbmes.auditorio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Mail mail,
        Front front,
        Api api
) {
    public record Mail(String from, boolean enabled) {}
    public record Front(String baseUrl) {}
    public record Api(String baseUrl) {}
}
