package br.gov.cbmes.auditorio.reservas.mail;

import br.gov.cbmes.auditorio.reservas.Reserva;
import br.gov.cbmes.auditorio.reservas.ReservaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class ReservaEmailListener {

    private static final Logger log = LoggerFactory.getLogger(ReservaEmailListener.class);

    private final ReservaRepository reservaRepository;
    private final ReservaMailService mailService;

    @Value("${app.portal.base-url:http://localhost:4200}")
    private String portalBaseUrl;

    @Value("${app.portal.checkin-path:/externo/checkin}")
    private String checkinPath;

    @Value("${app.portal.checkout-path:/externo/checkout}")
    private String checkoutPath;

    public ReservaEmailListener(
            ReservaRepository reservaRepository,
            ReservaMailService mailService
    ) {
        this.reservaRepository = reservaRepository;
        this.mailService = mailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCriada(ReservaSolicitacaoCriadaEvent evt) {
        Long id = evt.reservaId();
        log.info("[MAIL_EVT] CRIADA reservaId={}", id);

        Reserva r = reservaRepository.findById(id).orElse(null);
        if (r == null) {
            log.warn("[MAIL_EVT] Reserva não encontrada (CRIADA). reservaId={}", id);
            return;
        }

        if (r.getEmail() == null || r.getEmail().isBlank()) {
            log.warn("[MAIL_EVT] Reserva sem email do solicitante (CRIADA). reservaId={}", id);
            return;
        }

        try {
            log.info("[MAIL] Enviando 'Solicitação Recebida' para={} reservaId={}", r.getEmail(), id);
            mailService.enviarSolicitacaoRecebida(r);
            log.info("[MAIL] OK 'Solicitação Recebida' para={} reservaId={}", r.getEmail(), id);
        } catch (Exception ex) {
            log.error("[MAIL] FALHA ao enviar 'Solicitação Recebida' reservaId={} para={}", id, r.getEmail(), ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAprovada(ReservaAprovadaEvent evt) {
        Long id = evt.reservaId();
        log.info("[MAIL_EVT] APROVADA reservaId={}", id);

        Reserva r = reservaRepository.findById(id).orElse(null);
        if (r == null) {
            log.warn("[MAIL_EVT] Reserva não encontrada (APROVADA). reservaId={}", id);
            return;
        }

        if (r.getEmail() == null || r.getEmail().isBlank()) {
            log.warn("[MAIL_EVT] Reserva sem email do solicitante (APROVADA). reservaId={}", id);
            return;
        }

        String linkCheckin = montarLinkCheckin(r.getCheckinToken());
        String linkCheckout = montarLinkCheckout(r.getCheckoutToken());

        boolean hasCheckinToken = r.getCheckinToken() != null && !r.getCheckinToken().isBlank();
        boolean hasCheckoutToken = r.getCheckoutToken() != null && !r.getCheckoutToken().isBlank();

        if (!hasCheckinToken || !hasCheckoutToken) {
            log.warn("[MAIL_EVT] Tokens ausentes (APROVADA). reservaId={} checkinToken?={} checkoutToken?={}",
                    id, hasCheckinToken, hasCheckoutToken);
        }

        try {
            log.info("[MAIL] Enviando 'Solicitação Aprovada' para={} reservaId={} linkCheckin={} linkCheckout={}",
                    r.getEmail(), id, linkCheckin, linkCheckout);
            mailService.enviarSolicitacaoAprovada(r, linkCheckin, linkCheckout);
            log.info("[MAIL] OK 'Solicitação Aprovada' para={} reservaId={}", r.getEmail(), id);
        } catch (Exception ex) {
            log.error("[MAIL] FALHA ao enviar 'Solicitação Aprovada' reservaId={} para={}", id, r.getEmail(), ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onReprovada(ReservaReprovadaEvent evt) {
        Long id = evt.reservaId();
        log.info("[MAIL_EVT] REPROVADA reservaId={}", id);

        Reserva r = reservaRepository.findById(id).orElse(null);
        if (r == null) {
            log.warn("[MAIL_EVT] Reserva não encontrada (REPROVADA). reservaId={}", id);
            return;
        }

        if (r.getEmail() == null || r.getEmail().isBlank()) {
            log.warn("[MAIL_EVT] Reserva sem email do solicitante (REPROVADA). reservaId={}", id);
            return;
        }

        try {
            log.info("[MAIL] Enviando 'Solicitação Reprovada' para={} reservaId={}", r.getEmail(), id);
            mailService.enviarSolicitacaoReprovada(r);
            log.info("[MAIL] OK 'Solicitação Reprovada' para={} reservaId={}", r.getEmail(), id);
        } catch (Exception ex) {
            log.error("[MAIL] FALHA ao enviar 'Solicitação Reprovada' reservaId={} para={}", id, r.getEmail(), ex);
        }
    }

    private String montarLinkCheckin(String token) {
        if (token == null || token.isBlank()) return "—";
        return normalizeBase(portalBaseUrl)
                + normalizePath(checkinPath)
                + "?token=" + urlEncode(token);
    }

    private String montarLinkCheckout(String token) {
        if (token == null || token.isBlank()) return "—";
        return normalizeBase(portalBaseUrl)
                + normalizePath(checkoutPath)
                + "?token=" + urlEncode(token);
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String normalizeBase(String base) {
        if (base == null || base.isBlank()) return "http://localhost:4200";
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) return "";
        return path.startsWith("/") ? path : "/" + path;
    }
}
