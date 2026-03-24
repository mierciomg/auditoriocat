package br.gov.cbmes.auditorio.admin.configuracao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailConfigService {

    private static final String KEY_ENABLED = "mail.enabled";
    private static final String KEY_FROM = "mail.from";
    private static final String KEY_HOST = "mail.host";
    private static final String KEY_PORT = "mail.port";
    private static final String KEY_USERNAME = "mail.username";
    private static final String KEY_PASSWORD = "mail.password";
    private static final String KEY_SSL_TRUST = "mail.sslTrust";

    private static final List<String> ALL_KEYS = List.of(
            KEY_ENABLED,
            KEY_FROM,
            KEY_HOST,
            KEY_PORT,
            KEY_USERNAME,
            KEY_PASSWORD,
            KEY_SSL_TRUST
    );

    private final NamedParameterJdbcTemplate jdbc;

    @Value("${app.mail.enabled:false}")
    private boolean defaultEnabled;

    @Value("${app.mail.from:}")
    private String defaultFrom;

    @Value("${spring.mail.host:}")
    private String defaultHost;

    @Value("${spring.mail.port:587}")
    private int defaultPort;

    @Value("${spring.mail.username:}")
    private String defaultUsername;

    @Value("${spring.mail.password:}")
    private String defaultPassword;

    @Value("${spring.mail.properties.mail.smtp.ssl.trust:}")
    private String defaultSslTrust;

    public EmailConfigService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public EmailConfigResponse loadForAdmin() {
        Map<String, String> values = loadStoredValues();
        String effectivePassword = firstNonBlank(values.get(KEY_PASSWORD), defaultPassword);

        return new EmailConfigResponse(
                parseBoolean(values.get(KEY_ENABLED), defaultEnabled),
                firstNonBlank(values.get(KEY_FROM), defaultFrom),
                firstNonBlank(values.get(KEY_HOST), defaultHost),
                parseInteger(values.get(KEY_PORT), defaultPort),
                firstNonBlank(values.get(KEY_USERNAME), defaultUsername),
                !isBlank(effectivePassword),
                firstNonBlank(values.get(KEY_SSL_TRUST), defaultSslTrust)
        );
    }

    public EmailSettingsSnapshot loadEffectiveSettings() {
        Map<String, String> values = loadStoredValues();

        return new EmailSettingsSnapshot(
                parseBoolean(values.get(KEY_ENABLED), defaultEnabled),
                firstNonBlank(values.get(KEY_FROM), defaultFrom),
                firstNonBlank(values.get(KEY_HOST), defaultHost),
                parseInteger(values.get(KEY_PORT), defaultPort),
                firstNonBlank(values.get(KEY_USERNAME), defaultUsername),
                firstNonBlank(values.get(KEY_PASSWORD), defaultPassword),
                firstNonBlank(values.get(KEY_SSL_TRUST), defaultSslTrust)
        );
    }

    @Transactional
    public EmailConfigResponse save(EmailConfigUpdateRequest request, String updatedBy) {
        if (request.port() != null && request.port() <= 0) {
            throw new IllegalArgumentException("A porta SMTP deve ser maior que zero.");
        }

        upsert(KEY_ENABLED, request.enabled() == null ? null : Boolean.toString(Boolean.TRUE.equals(request.enabled())), updatedBy);
        upsert(KEY_FROM, trimToNull(request.from()), updatedBy);
        upsert(KEY_HOST, trimToNull(request.host()), updatedBy);
        upsert(KEY_PORT, request.port() == null ? null : String.valueOf(request.port()), updatedBy);
        upsert(KEY_USERNAME, trimToNull(request.username()), updatedBy);
        upsert(KEY_SSL_TRUST, trimToNull(request.sslTrust()), updatedBy);

        if (!isBlank(request.password())) {
            upsert(KEY_PASSWORD, request.password(), updatedBy);
        }

        return loadForAdmin();
    }

    private Map<String, String> loadStoredValues() {
        Map<String, String> out = new LinkedHashMap<>();
        for (String key : ALL_KEYS) {
            out.put(key, null);
        }

        jdbc.query("""
                        SELECT CHAVE, VALOR
                        FROM TB_APP_CONFIG
                        WHERE CHAVE IN (:keys)
                        """,
                new MapSqlParameterSource("keys", ALL_KEYS),
                (rs, rowNum) -> Map.entry(rs.getString("CHAVE"), rs.getString("VALOR"))
        ).forEach(entry -> out.put(entry.getKey(), entry.getValue()));

        return out;
    }

    private void upsert(String key, String value, String updatedBy) {
        jdbc.update("""
                MERGE INTO TB_APP_CONFIG dst
                USING (
                    SELECT :chave AS CHAVE, :valor AS VALOR, :updatedBy AS UPDATED_BY
                    FROM dual
                ) src
                ON (dst.CHAVE = src.CHAVE)
                WHEN MATCHED THEN
                    UPDATE SET dst.VALOR = src.VALOR,
                               dst.UPDATED_AT = SYSTIMESTAMP,
                               dst.UPDATED_BY = src.UPDATED_BY
                WHEN NOT MATCHED THEN
                    INSERT (CHAVE, VALOR, UPDATED_AT, UPDATED_BY)
                    VALUES (src.CHAVE, src.VALOR, SYSTIMESTAMP, src.UPDATED_BY)
                """,
                new MapSqlParameterSource()
                        .addValue("chave", key, Types.VARCHAR)
                        .addValue("valor", value, Types.VARCHAR)
                        .addValue("updatedBy", updatedBy, Types.VARCHAR)
        );
    }

    private static boolean parseBoolean(String raw, boolean fallback) {
        if (isBlank(raw)) return fallback;
        return Boolean.parseBoolean(raw);
    }

    private static int parseInteger(String raw, int fallback) {
        if (isBlank(raw)) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String firstNonBlank(String primary, String fallback) {
        return isBlank(primary) ? (fallback == null ? "" : fallback) : primary;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
