package br.gov.cbmes.auditorio.reservas.checklist;

import br.gov.cbmes.auditorio.reservas.Reserva;
import br.gov.cbmes.auditorio.reservas.ReservaRepository;
import br.gov.cbmes.auditorio.reservas.StatusReserva;
import br.gov.cbmes.auditorio.reservas.checklist.dto.ChecklistPublicView;
import br.gov.cbmes.auditorio.reservas.checklist.dto.ChecklistQuestionView;
import br.gov.cbmes.auditorio.reservas.checklist.dto.ChecklistSubmitRequest;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistQuestion;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoRespostaChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistOptionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistQuestionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.service.ChecklistService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ChecklistPublicService {

    private final ReservaRepository reservaRepo;
    private final ChecklistService templateService;
    private final ChecklistQuestionRepository questionRepo;
    private final ChecklistOptionRepository optionRepo;

    private static final ZoneId ZONE_BR = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DF = DateTimeFormatter.ISO_LOCAL_DATE;

    public ChecklistPublicService(
            ReservaRepository reservaRepo,
            ChecklistService templateService,
            ChecklistQuestionRepository questionRepo,
            ChecklistOptionRepository optionRepo
    ) {
        this.reservaRepo = reservaRepo;
        this.templateService = templateService;
        this.questionRepo = questionRepo;
        this.optionRepo = optionRepo;
    }

    @Transactional(readOnly = true)
    public ChecklistPublicView abrirCheckin(String token) {
        Reserva r = reservaRepo.findByCheckinToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token invalido."));

        validarReservaAprovada(r);
        Janela janela = janelaCheckin(r);
        ChecklistTemplate t = templateService.buscarAtivo(TipoChecklist.CHECKIN);

        return montarViewPublica(
                "CHECKIN",
                r,
                t,
                r.getCheckinRealizadoEm() != null,
                janela.permitido(),
                janela.motivo()
        );
    }

    @Transactional(readOnly = true)
    public ChecklistPublicView abrirCheckout(String token) {
        Reserva r = reservaRepo.findByCheckoutToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token invalido."));

        validarReservaAprovada(r);
        Janela janela = janelaCheckout(r);
        ChecklistTemplate t = templateService.buscarAtivo(TipoChecklist.CHECKOUT);

        return montarViewPublica(
                "CHECKOUT",
                r,
                t,
                r.getCheckoutRealizadoEm() != null,
                janela.permitido(),
                janela.motivo()
        );
    }

    private ChecklistPublicView montarViewPublica(
            String tipoChecklist,
            Reserva r,
            ChecklistTemplate t,
            boolean jaRespondido,
            boolean permitidoHoje,
            String motivoBloqueio
    ) {
        List<ChecklistQuestion> perguntas = questionRepo.findByTemplateIdOrderByOrdemAscIdAsc(t.getId());
        List<ChecklistQuestionView> viewPerguntas = new ArrayList<>();

        for (ChecklistQuestion p : perguntas) {
            if (!"S".equalsIgnoreCase(p.getAtivo())) {
                continue;
            }

            String key = "Q_" + p.getId();
            String label = p.getTexto();
            boolean required = "S".equalsIgnoreCase(p.getObrigatoria());
            String type = mapTipoParaFront(p.getTipoResposta());
            List<String> options = null;

            if (p.getTipoResposta() == TipoRespostaChecklist.SIM_NAO) {
                options = List.of("Sim", "Nao");
            }

            if (p.getTipoResposta() == TipoRespostaChecklist.MULTIPLA_ESCOLHA) {
                options = optionRepo.findByPerguntaIdOrderByOrdemAscIdAsc(p.getId()).stream()
                        .filter(o -> "S".equalsIgnoreCase(o.getAtivo()))
                        .map(o -> o.getTexto())
                        .toList();
            }

            viewPerguntas.add(new ChecklistQuestionView(key, label, type, required, options));
        }

        return new ChecklistPublicView(
                r.getId(),
                r.getTipoSolicitacao() != null ? r.getTipoSolicitacao().name() : "",
                r.getResponsavel(),
                r.getEmail(),
                r.getFinalidade(),
                r.getDataEvento() != null ? r.getDataEvento().format(DF) : null,
                r.getDataFim() != null ? r.getDataFim().format(DF) : null,
                r.getPeriodo() != null ? r.getPeriodo().name() : "INTEGRAL",
                tipoChecklist,
                permitidoHoje,
                jaRespondido,
                motivoBloqueio,
                viewPerguntas
        );
    }

    private String mapTipoParaFront(TipoRespostaChecklist tipo) {
        if (tipo == null) {
            return "TEXT";
        }
        return switch (tipo) {
            case TEXTO -> "TEXT";
            case SIM_NAO -> "RADIO";
            case MULTIPLA_ESCOLHA -> "CHECK";
        };
    }

    @Transactional
    public void responderCheckin(String token, ChecklistSubmitRequest body) {
        Reserva r = reservaRepo.findByCheckinToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token invalido."));

        validarReservaAprovada(r);
        Janela janela = janelaCheckin(r);
        if (!janela.permitido()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, janela.motivo());
        }
        if (r.getCheckinRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-in ja foi realizado.");
        }

        r.setCheckinRealizadoEm(body.now());
        r.setCheckinRealizadoPor(body.preenchidoPor());
        r.setCheckinRespostasJson(body.respostasJson());
        reservaRepo.save(r);
    }

    @Transactional
    public void responderCheckout(String token, ChecklistSubmitRequest body) {
        Reserva r = reservaRepo.findByCheckoutToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token invalido."));

        validarReservaAprovada(r);
        Janela janela = janelaCheckout(r);
        if (!janela.permitido()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, janela.motivo());
        }
        if (r.getCheckoutRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-out ja foi realizado.");
        }
        if (r.getCheckinRealizadoEm() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faca o check-in antes do check-out.");
        }

        r.setCheckoutRealizadoEm(body.now());
        r.setCheckoutRealizadoPor(body.preenchidoPor());
        r.setCheckoutRespostasJson(body.respostasJson());
        reservaRepo.save(r);
    }

    private void validarReservaAprovada(Reserva r) {
        if (r.getStatus() != StatusReserva.APROVADA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reserva nao esta aprovada.");
        }
    }

    private Janela janelaCheckin(Reserva r) {
        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate primeiroDia = r.getDataEvento();

        if (primeiroDia == null) {
            return new Janela(false, "Reserva sem data de evento.");
        }
        if (hoje.isAfter(primeiroDia)) {
            return new Janela(false, "Check-in disponivel somente ate o dia do agendamento (" + primeiroDia + ").");
        }
        return new Janela(true, null);
    }

    private Janela janelaCheckout(Reserva r) {
        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate ultimoDia = r.getDataFim() != null ? r.getDataFim() : r.getDataEvento();

        if (ultimoDia == null) {
            return new Janela(false, "Reserva sem data final.");
        }
        if (!hoje.equals(ultimoDia)) {
            return new Janela(false, "Check-out disponivel apenas no ultimo dia do agendamento (" + ultimoDia + ").");
        }
        return new Janela(true, null);
    }

    private record Janela(boolean permitido, String motivo) {}
}
