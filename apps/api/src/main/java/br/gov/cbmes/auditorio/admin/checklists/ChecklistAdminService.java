package br.gov.cbmes.auditorio.admin.checklists;

import br.gov.cbmes.auditorio.admin.checklists.dto.ChecklistAdminView;
import br.gov.cbmes.auditorio.reservas.Reserva;
import br.gov.cbmes.auditorio.reservas.ReservaRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistQuestion;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistQuestionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ChecklistAdminService {

    private final ReservaRepository reservaRepo;
    private final ChecklistTemplateRepository templateRepo;
    private final ChecklistQuestionRepository questionRepo;

    private static final DateTimeFormatter DF = DateTimeFormatter.ISO_LOCAL_DATE;

    public ChecklistAdminService(
            ReservaRepository reservaRepo,
            ChecklistTemplateRepository templateRepo,
            ChecklistQuestionRepository questionRepo
    ) {
        this.reservaRepo = reservaRepo;
        this.templateRepo = templateRepo;
        this.questionRepo = questionRepo;
    }

    @Transactional(readOnly = true)
    public List<ChecklistAdminView> listar(String de, String ate, TipoChecklist tipo, Long reservaId, String q) {
        LocalDate dtDe = LocalDate.parse(de, DF);
        LocalDate dtAte = LocalDate.parse(ate, DF);

        List<Reserva> base = (reservaId != null)
                ? reservaRepo.findById(reservaId).map(List::of).orElse(List.of())
                : reservaRepo.findWithChecklistRespondido().stream()
                .filter(r -> dentroDoPeriodo(dtDe, dtAte, r))
                .toList();

        Map<String, String> mapCheckin = carregarMapaPerguntas(TipoChecklist.CHECKIN);
        Map<String, String> mapCheckout = carregarMapaPerguntas(TipoChecklist.CHECKOUT);

        List<ChecklistAdminView> out = new ArrayList<>();

        for (Reserva r : base) {
            if (tipo == null || tipo == TipoChecklist.CHECKIN) {
                if (r.getCheckinRealizadoEm() != null) {
                    String json = r.getCheckinRespostasJson();
                    if (q == null || q.isBlank() || (json != null && json.toLowerCase().contains(q.toLowerCase()))) {
                        out.add(new ChecklistAdminView(
                                TipoChecklist.CHECKIN,
                                r.getId(),
                                r.getResponsavel(),
                                r.getEmail(),
                                r.getFinalidade(),
                                r.getDataEvento() != null ? r.getDataEvento().format(DF) : null,
                                r.getPeriodo() != null ? r.getPeriodo().name() : null,
                                r.getCheckinRealizadoEm().toString(),
                                r.getCheckinRealizadoPor(),
                                json,
                                mapCheckin
                        ));
                    }
                }
            }

            if (tipo == null || tipo == TipoChecklist.CHECKOUT) {
                if (r.getCheckoutRealizadoEm() != null) {
                    String json = r.getCheckoutRespostasJson();
                    if (q == null || q.isBlank() || (json != null && json.toLowerCase().contains(q.toLowerCase()))) {
                        out.add(new ChecklistAdminView(
                                TipoChecklist.CHECKOUT,
                                r.getId(),
                                r.getResponsavel(),
                                r.getEmail(),
                                r.getFinalidade(),
                                r.getDataEvento() != null ? r.getDataEvento().format(DF) : null,
                                r.getPeriodo() != null ? r.getPeriodo().name() : null,
                                r.getCheckoutRealizadoEm().toString(),
                                r.getCheckoutRealizadoPor(),
                                json,
                                mapCheckout
                        ));
                    }
                }
            }
        }

        out.sort(Comparator.comparing(ChecklistAdminView::realizadoEm).reversed());
        return out;
    }

    private Map<String, String> carregarMapaPerguntas(TipoChecklist tipo) {
        Optional<ChecklistTemplate> template = templateRepo.findFirstByTipoChecklistAndAtivoOrderByCreatedAtDesc(tipo, "S");
        if (template.isEmpty()) {
            return Collections.emptyMap();
        }

        List<ChecklistQuestion> perguntas = questionRepo.findByTemplateIdOrderByOrdemAscIdAsc(template.get().getId());
        return perguntas.stream()
                .filter(p -> "S".equalsIgnoreCase(p.getAtivo()))
                .collect(Collectors.toMap(
                        p -> "Q_" + p.getId(),
                        ChecklistQuestion::getTexto,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }

    private boolean dentroDoPeriodo(LocalDate de, LocalDate ate, Reserva r) {
        LocalDate checkin = r.getCheckinRealizadoEm() != null ? r.getCheckinRealizadoEm().toLocalDate() : null;
        LocalDate checkout = r.getCheckoutRealizadoEm() != null ? r.getCheckoutRealizadoEm().toLocalDate() : null;

        return (checkin != null && !checkin.isBefore(de) && !checkin.isAfter(ate))
                || (checkout != null && !checkout.isBefore(de) && !checkout.isAfter(ate));
    }
}
