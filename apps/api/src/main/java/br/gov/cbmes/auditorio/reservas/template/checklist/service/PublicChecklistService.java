package br.gov.cbmes.auditorio.reservas.template.checklist.service;

import br.gov.cbmes.auditorio.reservas.Reserva;
import br.gov.cbmes.auditorio.reservas.ReservaRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistOption;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistQuestion;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistOptionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistQuestionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistTemplateRepository;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.FormResponse;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.OpcaoResponse;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.PerguntaResponse;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.SubmitRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PublicChecklistService {

    private static final String SIM = "S";

    private final ReservaRepository reservaRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistQuestionRepository questionRepository;
    private final ChecklistOptionRepository optionRepository;
    private final ObjectMapper objectMapper;

    public PublicChecklistService(
            ReservaRepository reservaRepository,
            ChecklistTemplateRepository templateRepository,
            ChecklistQuestionRepository questionRepository,
            ChecklistOptionRepository optionRepository,
            ObjectMapper objectMapper
    ) {
        this.reservaRepository = reservaRepository;
        this.templateRepository = templateRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.objectMapper = objectMapper;
    }

    public FormResponse carregarFormulario(TipoChecklist tipo, String token) {
        Reserva reserva = buscarReservaPorToken(tipo, token);

        // busca template ativo (método que existe no repo atual)
        ChecklistTemplate template = templateRepository
                .findFirstByTipoChecklistAndAtivoOrderByCreatedAtDesc(tipo, SIM)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Não existe template ativo para " + tipo
                ));

        // busca perguntas (método que existe no repo atual)
        List<ChecklistQuestion> perguntas = questionRepository
                .findByTemplateIdOrderByOrdemAscIdAsc(template.getId());

        // como não existe findByPerguntaIds no repo atual,
        // montamos o map carregando por pergunta (mantém tipagem e compila)
        Map<Long, List<ChecklistOption>> opcoesPorPergunta = perguntas.stream()
                .collect(Collectors.toMap(
                        ChecklistQuestion::getId,
                        p -> optionRepository.findByPerguntaIdOrderByOrdemAscIdAsc(p.getId())
                ));

        List<PerguntaResponse> perguntasResponse = perguntas.stream().map(p -> {
            List<OpcaoResponse> opcoes = opcoesPorPergunta.getOrDefault(p.getId(), List.of())
                    .stream()
                    .sorted(Comparator.comparing(ChecklistOption::getOrdem))
                    .map(o -> new OpcaoResponse(o.getId(), o.getTexto(), o.getValor(), o.getOrdem()))
                    .toList();

            return new PerguntaResponse(
                    p.getId(),
                    p.getTexto(),
                    p.getDica(),
                    p.getTipoResposta(),
                    p.getObrigatoria(),
                    p.getOrdem(),
                    opcoes
            );
        }).toList();

        return new FormResponse(
                reserva.getId(),
                tipo,
                template.getId(),
                template.getTitulo(),
                template.getDescricao(),
                perguntasResponse
        );
    }

    public void salvarRespostas(TipoChecklist tipo, String token, SubmitRequest body) {
        Reserva reserva = buscarReservaPorToken(tipo, token);

        // bloqueio de reenvio
        if (tipo == TipoChecklist.CHECKIN && reserva.getCheckinRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-in já foi realizado.");
        }
        if (tipo == TipoChecklist.CHECKOUT && reserva.getCheckoutRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-out já foi realizado.");
        }

        String json = toJson(body);

        if (tipo == TipoChecklist.CHECKIN) {
            reserva.setCheckinRespostasJson(json);
            reserva.setCheckinRealizadoEm(OffsetDateTime.now());
        } else {
            reserva.setCheckoutRespostasJson(json);
            reserva.setCheckoutRealizadoEm(OffsetDateTime.now());
        }

        reservaRepository.save(reserva);
    }

    private Reserva buscarReservaPorToken(TipoChecklist tipo, String token) {
        Optional<Reserva> opt = (tipo == TipoChecklist.CHECKIN)
                ? reservaRepository.findByCheckinToken(token)
                : reservaRepository.findByCheckoutToken(token);

        return opt.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Token inválido ou reserva não encontrada."
        ));
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao serializar respostas.");
        }
    }
}
