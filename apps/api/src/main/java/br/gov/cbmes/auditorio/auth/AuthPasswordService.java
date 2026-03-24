package br.gov.cbmes.auditorio.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class AuthPasswordService {

    private static final Logger log = LoggerFactory.getLogger(AuthPasswordService.class);

    private final JdbcTemplate jdbc;
    private final JavaMailSender mailSender;
    private final PasswordEncoder encoder;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String mailFrom;

    private final SecureRandom random = new SecureRandom();

    public AuthPasswordService(JdbcTemplate jdbc, JavaMailSender mailSender, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.mailSender = mailSender;
        this.encoder = encoder;
    }

    /**
     * Fluxo:
     * - encontra usuário por login OU email
     * - gera senha temporária
     * - tenta ENVIAR email primeiro (se falhar, não altera nada)
     * - se enviar ok, salva hash e marca PRIMEIRO_ACESSO='S'
     *
     * Controller deve responder genérico sempre.
     */
    @Transactional
    public void requestTemporaryPassword(String loginOuEmail) {
        String key = loginOuEmail == null ? "" : loginOuEmail.trim().toLowerCase(Locale.ROOT);
        if (key.isBlank()) return;

        UserRow u = findUserByLoginOrEmail(key);
        if (u == null) return;

        if (!mailEnabled) {
            log.warn("Recuperação de senha solicitada para login/email='{}', mas app.mail.enabled=false. Nenhum e-mail será enviado e a senha NÃO será alterada.", key);
            return;
        }

        if (u.email() == null || u.email().isBlank()) {
            log.warn("Recuperação de senha solicitada para login/email='{}', mas o usuário ID={} não possui EMAIL cadastrado. Senha NÃO será alterada.", key, u.id());
            return;
        }

        String tempPassword = generateTempPassword(14);

        // 1) envia primeiro (se der erro, transação faz rollback e não muda nada)
        try {
            sendTemporaryPasswordEmail(u.email(), u.nome(), u.login(), tempPassword);
        } catch (MailException ex) {
            log.error("Falha ao enviar e-mail de recuperação para userId={}, email='{}'. Senha NÃO foi alterada.", u.id(), u.email(), ex);
            throw ex; // importante para rollback
        } catch (RuntimeException ex) {
            log.error("Erro inesperado no envio de recuperação para userId={}, email='{}'. Senha NÃO foi alterada.", u.id(), u.email(), ex);
            throw ex;
        }

        // 2) só depois do envio OK, persiste a senha
        String hash = encoder.encode(tempPassword);

        jdbc.update("""
            UPDATE TB_USUARIO
               SET SENHA_HASH = ?,
                   PRIMEIRO_ACESSO = 'S',
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
            """, hash, u.id());

        log.info("Recuperação de senha: e-mail enviado e senha temporária gravada para userId={}, login='{}'.", u.id(), u.login());
    }

    @Transactional(readOnly = true)
    public boolean mustChangePassword(String login) {
        try {
            String flag = jdbc.queryForObject("""
                SELECT PRIMEIRO_ACESSO
                  FROM TB_USUARIO
                 WHERE LOWER(LOGIN) = LOWER(?)
                   AND ATIVO = 'S'
                """, String.class, login);
            return "S".equalsIgnoreCase(flag);
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Transactional
    public void changePassword(String login, String senhaAtual, String novaSenha) {
        if (senhaAtual == null || senhaAtual.isBlank() || novaSenha == null || novaSenha.isBlank()) {
            throw new IllegalArgumentException("Senha inválida.");
        }
        if (novaSenha.length() < 8) {
            throw new IllegalArgumentException("A nova senha deve ter pelo menos 8 caracteres.");
        }

        UserCred u = findUserCredByLogin(login);
        if (u == null) {
            throw new IllegalArgumentException("Usuário inválido.");
        }

        if (!encoder.matches(senhaAtual, u.senhaHash())) {
            throw new IllegalArgumentException("Senha atual inválida.");
        }

        String hash = encoder.encode(novaSenha);

        jdbc.update("""
            UPDATE TB_USUARIO
               SET SENHA_HASH = ?,
                   PRIMEIRO_ACESSO = 'N',
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
            """, hash, u.id());
    }

    // ----------------- helpers -----------------

    private UserRow findUserByLoginOrEmail(String keyLower) {
        try {
            return jdbc.queryForObject("""
                SELECT ID, NOME, EMAIL, LOGIN
                  FROM TB_USUARIO
                 WHERE ATIVO = 'S'
                   AND (LOWER(LOGIN) = ? OR LOWER(EMAIL) = ?)
                 FETCH FIRST 1 ROWS ONLY
                """,
                    (rs, rowNum) -> new UserRow(
                            rs.getLong("ID"),
                            rs.getString("NOME"),
                            rs.getString("EMAIL"),
                            rs.getString("LOGIN")
                    ),
                    keyLower, keyLower
            );
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private UserCred findUserCredByLogin(String login) {
        try {
            return jdbc.queryForObject("""
                SELECT ID, SENHA_HASH
                  FROM TB_USUARIO
                 WHERE ATIVO = 'S'
                   AND LOWER(LOGIN) = LOWER(?)
                """,
                    (rs, rowNum) -> new UserCred(
                            rs.getLong("ID"),
                            rs.getString("SENHA_HASH")
                    ),
                    login
            );
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private void sendTemporaryPasswordEmail(String toEmail, String nome, String login, String tempPassword) {
        SimpleMailMessage msg = new SimpleMailMessage();

        // From (opcional, mas recomendado)
        String from = (mailFrom == null) ? "" : mailFrom.trim();
        if (!from.isBlank()) {
            msg.setFrom(from);
        }

        msg.setTo(toEmail);
        msg.setSubject("[Auditório] Recuperação de senha");
        msg.setText("""
                Olá%s,

                Foi solicitada a recuperação de senha do Sistema de Reservas do Auditório.

                Login: %s
                Senha temporária:
                %s

                Ao entrar no sistema, troque a senha imediatamente.

                Se você não solicitou isso, ignore este e-mail.
                """.formatted(
                (nome == null || nome.isBlank()) ? "" : " " + nome.trim(),
                (login == null || login.isBlank()) ? "(não informado)" : login.trim(),
                tempPassword
        ));

        mailSender.send(msg);
    }

    private String generateTempPassword(int len) {
        final String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#%!";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            int idx = random.nextInt(alphabet.length());
            sb.append(alphabet.charAt(idx));
        }
        return sb.toString();
    }

    private record UserRow(long id, String nome, String email, String login) {}
    private record UserCred(long id, String senhaHash) {}
}
