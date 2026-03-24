package br.gov.cbmes.auditorio.reservas.mail;

import br.gov.cbmes.auditorio.admin.configuracao.EmailConfigService;
import br.gov.cbmes.auditorio.admin.configuracao.EmailSettingsSnapshot;
import br.gov.cbmes.auditorio.reservas.Reserva;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.eclipse.angus.mail.util.MailSSLSocketFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.security.GeneralSecurityException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Properties;

@Service
public class ReservaMailService {

    private static final Logger log = LoggerFactory.getLogger(ReservaMailService.class);

    private final EmailConfigService emailConfigService;

    @Value("${spring.mail.properties.mail.smtp.auth:true}")
    private boolean smtpAuth;

    @Value("${spring.mail.properties.mail.smtp.starttls.enable:true}")
    private boolean startTlsEnable;

    @Value("${spring.mail.properties.mail.smtp.starttls.required:true}")
    private boolean startTlsRequired;

    @Value("${spring.mail.properties.mail.smtp.connectiontimeout:10000}")
    private int connectionTimeout;

    @Value("${spring.mail.properties.mail.smtp.timeout:10000}")
    private int timeout;

    @Value("${spring.mail.properties.mail.smtp.writetimeout:10000}")
    private int writeTimeout;

    @Value("${spring.mail.properties.mail.smtp.ssl.protocols:TLSv1.2 TLSv1.3}")
    private String sslProtocols;

    @Value("${spring.mail.properties.mail.smtp.localhost:localhost}")
    private String smtpLocalhost;

    @Value("${spring.mail.properties.mail.debug:false}")
    private boolean mailDebug;

    public ReservaMailService(EmailConfigService emailConfigService) {
        this.emailConfigService = emailConfigService;
    }

    @Async
    public void enviarSolicitacaoRecebida(Reserva r) {
        String subject = "CBMES Audit\u00f3rio - Solicita\u00e7\u00e3o recebida (em an\u00e1lise) - ID " + r.getId();
        String html = montarHtmlRecebida(r);
        enviar(r.getEmail(), subject, html);
    }

    @Async
    public void enviarSolicitacaoAprovada(Reserva r, String linkCheckin, String linkCheckout) {
        String linkCheckinCorrigido = normalizarLinkPublico(linkCheckin, "checkin");
        String linkCheckoutCorrigido = normalizarLinkPublico(linkCheckout, "checkout");

        String subject = "CBMES Audit\u00f3rio - Solicita\u00e7\u00e3o APROVADA - ID " + r.getId();
        String html = montarHtmlAprovada(r, linkCheckinCorrigido, linkCheckoutCorrigido);
        enviar(r.getEmail(), subject, html);
    }

    @Async
    public void enviarSolicitacaoReprovada(Reserva r) {
        String subject = "CBMES Audit\u00f3rio - Solicita\u00e7\u00e3o REPROVADA - ID " + r.getId();
        String html = montarHtmlReprovada(r);
        enviar(r.getEmail(), subject, html);
    }

    private void enviar(String to, String subject, String html) {
        EmailSettingsSnapshot settings = emailConfigService.loadEffectiveSettings();

        if (!settings.enabled()) {
            log.info("[MAIL] mail.enabled=false -> envio ignorado. to={} subject={}", to, subject);
            return;
        }

        if (to == null || to.isBlank()) {
            log.warn("[MAIL] destinat\u00e1rio vazio -> envio ignorado. subject={}", subject);
            return;
        }

        JavaMailSenderImpl mailSender = criarMailSender(settings);
        log.info("[MAIL] sender host={} port={} user={} fromCfg={}",
                safe(mailSender.getHost()), mailSender.getPort(), safe(mailSender.getUsername()), safe(settings.from()));

        String fromFinal = escolherFromValido(settings.from(), settings.username());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(parseAddress(fromFinal));
            helper.setTo(to.trim());
            helper.setSubject(subject);
            helper.setText(html, true);

            mailSender.send(message);
            log.info("[MAIL] enviado com sucesso. to={} subject={} from={}", to, subject, fromFinal);

        } catch (MailException ex) {
            log.error("[MAIL] falha ao enviar. to={} subject={} from={} msg={}",
                    to, subject, fromFinal, ex.getMessage(), ex);

            if (isBlank(mailSender.getHost()) || Objects.equals("localhost", mailSender.getHost())) {
                log.error("[MAIL] SMTP possivelmente NAO configurado. Defina host/port/username/password na tela administrativa.");
            }

        } catch (Exception ex) {
            log.error("[MAIL] erro inesperado ao enviar. to={} subject={} from={} msg={}",
                    to, subject, fromFinal, ex.getMessage(), ex);
        }
    }

    private JavaMailSenderImpl criarMailSender(EmailSettingsSnapshot settings) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(settings.host());
        sender.setPort(settings.port());
        sender.setUsername(settings.username());
        sender.setPassword(settings.password());

        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", smtpAuth);
        props.put("mail.smtp.starttls.enable", startTlsEnable);
        props.put("mail.smtp.starttls.required", startTlsRequired);
        props.put("mail.smtp.connectiontimeout", connectionTimeout);
        props.put("mail.smtp.timeout", timeout);
        props.put("mail.smtp.writetimeout", writeTimeout);
        props.put("mail.smtp.ssl.protocols", sslProtocols);
        props.put("mail.smtp.localhost", smtpLocalhost);
        props.put("mail.debug", mailDebug);
        props.put("mail.smtp.ssl.checkserveridentity", false);
        configurarSocketFactoryTls(props);

        String sslTrust = !isBlank(settings.sslTrust()) ? settings.sslTrust() : settings.host();
        if (!isBlank(sslTrust)) {
            props.put("mail.smtp.ssl.trust", sslTrust);
        } else {
            props.put("mail.smtp.ssl.trust", "*");
        }

        return sender;
    }

    private void configurarSocketFactoryTls(Properties props) {
        try {
            MailSSLSocketFactory socketFactory = new MailSSLSocketFactory();
            socketFactory.setTrustAllHosts(true);
            props.put("mail.smtp.ssl.socketFactory", socketFactory);
        } catch (GeneralSecurityException ex) {
            log.warn("[MAIL] nao foi possivel inicializar MailSSLSocketFactory trust-all: {}", ex.getMessage());
        }
    }

    private String escolherFromValido(String configuredFrom, String fallbackSmtpUser) {
        String cfg = safe(configuredFrom);
        if (!cfg.isBlank()) {
            try {
                InternetAddress addr = parseAddress(cfg);
                if (!isBlank(addr.getAddress())) {
                    return cfg;
                }
            } catch (Exception ignored) {
                // cai no fallback abaixo
            }
        }

        String fb = safe(fallbackSmtpUser);
        if (!fb.isBlank()) {
            log.warn("[MAIL] app.mail.from inv\u00e1lido/vazio -> usando spring.mail.username como FROM: {}", fb);
            return fb;
        }

        log.warn("[MAIL] app.mail.from e spring.mail.username vazios -> FROM generico podera falhar.");
        return "no-reply@cbmes.gov.br";
    }

    private InternetAddress parseAddress(String raw) throws Exception {
        InternetAddress[] parsed = InternetAddress.parse(raw, true);
        if (parsed.length == 0) {
            throw new IllegalArgumentException("FROM inv\u00e1lido: " + raw);
        }
        return parsed[0];
    }

    private String montarHtmlRecebida(Reserva r) {
        return baseHtml(
                "Solicita\u00e7\u00e3o recebida",
                "Sua solicita\u00e7\u00e3o foi enviada e est\u00e1 em an\u00e1lise.",
                blocoDados(r),
                "<p style=\"margin:16px 0 0\">Caso precise, responda este e-mail informando o ID da solicita\u00e7\u00e3o.</p>"
        );
    }

    private String montarHtmlAprovada(Reserva r, String linkCheckin, String linkCheckout) {
        String links = ""
                + "<p style=\"margin:16px 0 8px\"><b>Links para o dia do evento</b></p>"
                + "<ul style=\"margin:0; padding-left:18px\">"
                + "<li>Check-in: <a href=\"" + esc(linkCheckin) + "\">" + esc(linkCheckin) + "</a></li>"
                + "<li>Check-out: <a href=\"" + esc(linkCheckout) + "\">" + esc(linkCheckout) + "</a></li>"
                + "</ul>";

        return baseHtml(
                "Solicita\u00e7\u00e3o aprovada",
                "Sua solicita\u00e7\u00e3o foi aprovada. Guarde os links abaixo para realizar Check-in e Check-out.",
                blocoDados(r),
                links
        );
    }

    private String montarHtmlReprovada(Reserva r) {
        String just = r.getJustificativa() != null ? r.getJustificativa() : "-";
        String bloco = ""
                + blocoDados(r)
                + "<p style=\"margin:16px 0 0\"><b>Justificativa</b></p>"
                + "<div style=\"white-space:pre-wrap; background:#f8fafc; border:1px solid #e2e8f0; padding:12px; border-radius:8px\">"
                + esc(just)
                + "</div>";

        return baseHtml(
                "Solicita\u00e7\u00e3o reprovada",
                "Sua solicita\u00e7\u00e3o n\u00e3o foi aprovada, conforme justificativa abaixo.",
                bloco,
                ""
        );
    }

    private String blocoDados(Reserva r) {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String dataIni = r.getDataEvento() != null ? r.getDataEvento().format(df) : "-";
        String dataFim = r.getDataFim() != null ? r.getDataFim().format(df) : dataIni;

        return ""
                + "<table style=\"width:100%; border-collapse:collapse; margin-top:10px\">"
                + tr("ID", String.valueOf(r.getId()))
                + tr("Tipo", String.valueOf(r.getTipoSolicitacao()))
                + tr("Status", String.valueOf(r.getStatus()))
                + tr("Respons\u00e1vel", esc(r.getResponsavel()))
                + tr("Institui\u00e7\u00e3o", esc(r.getInstituicao()))
                + tr("E-mail", esc(r.getEmail()))
                + tr("Telefone", esc(r.getTelefone()))
                + tr("Finalidade", esc(r.getFinalidade()))
                + tr("Data", esc(dataIni) + " at\u00e9 " + esc(dataFim))
                + tr("Per\u00edodo", esc(r.getPeriodo() != null ? r.getPeriodo().name() : "INTEGRAL"))
                + "</table>";
    }

    private String baseHtml(String titulo, String subtitulo, String corpo, String extra) {
        return ""
                + "<div style=\"font-family:Arial, sans-serif; font-size:14px; color:#0f172a\">"
                + "<div style=\"max-width:720px; margin:0 auto; padding:18px\">"
                + "<h2 style=\"margin:0 0 4px\">" + esc(titulo) + "</h2>"
                + "<div style=\"color:#475569; margin-bottom:14px\">" + esc(subtitulo) + "</div>"
                + "<div>" + corpo + "</div>"
                + "<div>" + extra + "</div>"
                + "<hr style=\"margin:18px 0; border:none; border-top:1px solid #e2e8f0\"/>"
                + "<div style=\"color:#64748b; font-size:12px\">CBMES - Portal de Agendamento do Audit\u00f3rio</div>"
                + "</div>"
                + "</div>";
    }

    private String tr(String k, String v) {
        return ""
                + "<tr>"
                + "<td style=\"padding:8px; border:1px solid #e2e8f0; width:180px; background:#f8fafc\"><b>" + esc(k) + "</b></td>"
                + "<td style=\"padding:8px; border:1px solid #e2e8f0\">" + (v == null ? "-" : v) + "</td>"
                + "</tr>";
    }

    private String normalizarLinkPublico(String link, String tipo) {
        if (link == null || link.isBlank()) {
            return link;
        }
        if (link.contains("/externo/" + tipo)) {
            return link;
        }

        String alvo = "/" + tipo;
        int idx = link.indexOf(alvo);
        if (idx < 0) {
            return link;
        }

        int after = idx + alvo.length();
        boolean okBoundary = after == link.length()
                || link.charAt(after) == '?'
                || link.charAt(after) == '#'
                || link.charAt(after) == '/';

        if (!okBoundary) {
            return link;
        }

        String corrigido = link.substring(0, idx) + "/externo" + link.substring(idx);
        log.info("[MAIL] link {} normalizado: {} -> {}", tipo, link, corrigido);
        return corrigido;
    }

    private String esc(String s) {
        if (s == null) {
            return "-";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
