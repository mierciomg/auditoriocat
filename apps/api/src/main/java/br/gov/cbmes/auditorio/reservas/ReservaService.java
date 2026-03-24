package br.gov.cbmes.auditorio.reservas;

import br.gov.cbmes.auditorio.reservas.dto.ReservaCreateRequest;
import br.gov.cbmes.auditorio.reservas.dto.ReservaPageResponse;
import br.gov.cbmes.auditorio.reservas.dto.ReservaResponse;
import br.gov.cbmes.auditorio.reservas.dto.publico.*;
import br.gov.cbmes.auditorio.reservas.mail.ReservaAprovadaEvent;
import br.gov.cbmes.auditorio.reservas.mail.ReservaReprovadaEvent;
import br.gov.cbmes.auditorio.reservas.mail.ReservaSolicitacaoCriadaEvent;
import br.gov.cbmes.auditorio.termo.repository.TermoConsentimentoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final TermoConsentimentoRepository termoRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    private final Path uploadDir;
    private final String backendBaseUrl;
    private final String portalBaseUrl;

    // ✅ timezone institucional
    private static final ZoneId ZONE_BR = ZoneId.of("America/Sao_Paulo");

    public ReservaService(
            ReservaRepository reservaRepository,
            TermoConsentimentoRepository termoRepository,
            ApplicationEventPublisher eventPublisher,
            ObjectMapper objectMapper,
            @Value("${app.upload-dir:${app.uploadDir:uploads}}") String uploadDir,
            @Value("${app.backend-base-url:${app.backendBaseUrl:http://localhost:8080}}") String backendBaseUrl,
            @Value("${app.portal.base-url:http://localhost:4200}") String portalBaseUrl
    ) {
        this.reservaRepository = reservaRepository;
        this.termoRepository = termoRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.backendBaseUrl = backendBaseUrl;
        this.portalBaseUrl = portalBaseUrl;
    }

    // =====================================================
    // EVENTOS: publica AFTER COMMIT (para e-mail ficar confiável)
    // =====================================================
    private void publishAfterCommit(Object event) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventPublisher.publishEvent(event);
                }
            });
        } else {
            // fallback (caso seja chamado fora de transação)
            eventPublisher.publishEvent(event);
        }
    }

    // -----------------------------
    // CRIAR (sempre PENDENTE)
    // + EMAIL (1) after-commit: "recebida/em análise"
    // -----------------------------
    @Transactional
    public ReservaResponse criar(ReservaCreateRequest req, MultipartFile anexo) {

        LocalDate hoje = LocalDate.now(ZONE_BR);

        LocalDate dataInicio = req.dataEvento();
        if (dataInicio == null) {
            throw new IllegalArgumentException("Data inicial é obrigatória.");
        }

        // ✅ BLOQUEIO BACK: não permite data inicial no passado
        if (dataInicio.isBefore(hoje)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível realizar solicitação para data no passado."
            );
        }

        LocalDate dataFim = (req.dataFim() != null ? req.dataFim() : dataInicio);

        // ✅ BLOQUEIO BACK: não permite data final no passado
        if (dataFim.isBefore(hoje)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível realizar solicitação para data no passado."
            );
        }

        // se vier invertido, troca
        if (dataFim.isBefore(dataInicio)) {
            LocalDate tmp = dataInicio;
            dataInicio = dataFim;
            dataFim = tmp;
        }

        Periodo periodo = (req.periodo() != null ? req.periodo() : Periodo.INTEGRAL);

        if (req.termoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Termo de Consentimento é obrigatório.");
        }
        if (!Boolean.TRUE.equals(req.aceiteTermo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "É necessário concordar com o Termo de Consentimento para enviar a solicitação."
            );
        }

        var termo = termoRepository.findById(req.termoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Termo de Consentimento não encontrado."
                ));

        if (termo.getAtivo() == null || termo.getAtivo() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Termo de Consentimento informado não está ativo."
            );
        }

        List<Reserva> aprovadas = reservaRepository.findAprovadasSobrepostas(dataInicio, dataFim);
        boolean existeConflito = aprovadas.stream()
                .anyMatch(ap -> conflitaPeriodo(ap.getPeriodo(), periodo));

        if (existeConflito) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe uma reserva APROVADA para o período informado no intervalo de datas selecionado."
            );
        }

        Reserva r = new Reserva();

        r.setTipoSolicitacao(req.tipoSolicitacao());
        r.setStatus(StatusReserva.PENDENTE);

        r.setInstituicao(req.instituicao());
        r.setResponsavel(req.responsavel());
        r.setEmail(req.email());
        r.setTelefone(req.telefone());
        r.setFinalidade(req.finalidade());

        r.setDataEvento(dataInicio);
        r.setDataFim(dataFim);
        r.setPeriodo(periodo);

        r.setObservacoes(req.observacoes());

        r.setTermoId(termo.getId());
        r.setTermoVersao(termo.getVersao());
        r.setTermoAceitoEm(OffsetDateTime.now());

        Reserva salva = reservaRepository.save(r);

        if (anexo != null && !anexo.isEmpty()) {
            salvarAnexoNoDisco(salva, anexo);
            salva = reservaRepository.save(salva);
        }

        // ✅ publica AFTER COMMIT (e-mail de solicitação criada)
        publishAfterCommit(new ReservaSolicitacaoCriadaEvent(salva.getId()));

        return toResponse(salva);
    }

    private void salvarAnexoNoDisco(Reserva reserva, MultipartFile anexo) {
        try {
            Files.createDirectories(this.uploadDir);

            Path pastaReserva = this.uploadDir.resolve("reservas").resolve(String.valueOf(reserva.getId()));
            Files.createDirectories(pastaReserva);

            String original = (anexo.getOriginalFilename() != null ? anexo.getOriginalFilename() : "anexo");
            String safeName = sanitizarNomeArquivo(original);

            String finalName = UUID.randomUUID() + "_" + safeName;

            Path destino = pastaReserva.resolve(finalName).normalize();

            Files.copy(anexo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

            reserva.setAnexoNome(original);
            reserva.setAnexoPath(destino.toString());
            reserva.setAnexoContentType(anexo.getContentType());

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Falha ao salvar anexo. Tente novamente.",
                    e
            );
        }
    }

    private String sanitizarNomeArquivo(String nome) {
        String n = nome.replace("\\", "_").replace("/", "_");
        return n.replaceAll("[\\r\\n\\t]", "_");
    }

    // -----------------------------
    // BUSCAR / LISTAR
    // -----------------------------
    @Transactional(readOnly = true)
    public ReservaResponse buscar(Long id) {
        Reserva r = reservaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada."));
        return toResponse(r);
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listar() {
        return reservaRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listarPorIntervalo(LocalDate de, LocalDate ate) {
        return reservaRepository.findByIntervalo(de, ate)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // -----------------------------
    // ANEXO
    // -----------------------------
    @Transactional(readOnly = true)
    public AnexoArquivo carregarAnexo(Long id) {
        Reserva r = reservaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva não encontrada."));

        if (r.getAnexoPath() == null || r.getAnexoPath().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva não possui anexo.");
        }

        try {
            Path path = Paths.get(r.getAnexoPath()).toAbsolutePath().normalize();
            Resource resource = new UrlResource(path.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Anexo não encontrado no servidor.");
            }

            String contentType = (r.getAnexoContentType() != null ? r.getAnexoContentType() : "application/octet-stream");
            String fileName = (r.getAnexoNome() != null ? r.getAnexoNome() : "anexo");

            return new AnexoArquivo(resource, contentType, fileName);

        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao acessar anexo.", e);
        }
    }

    public record AnexoArquivo(Resource resource, String contentType, String fileName) {}

    @Transactional(readOnly = true)
    public ReservaPageResponse listarPaginado(
            StatusReserva status,
            TipoSolicitacao tipo,
            Periodo periodo,
            int page,
            int size
    ) {
        int pageNumber = Math.max(page, 0);
        int pageSize = Math.min(Math.max(size, 1), 100);
        var pageable = PageRequest.of(
                pageNumber,
                pageSize,
                Sort.by(Sort.Order.desc("dataEvento"), Sort.Order.desc("id"))
        );

        var result = reservaRepository.findByFiltros(status, tipo, periodo, pageable);

        return new ReservaPageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    // -----------------------------
    // APROVAR / REPROVAR
    // -----------------------------
    @Transactional
    public ReservaResponse aprovar(Long id, String justificativa, Authentication auth) {
        Reserva r = buscarReservaParaTratamento(id, auth);

        if (r.getStatus() != StatusReserva.PENDENTE) {
            throw new IllegalArgumentException("Apenas solicitações PENDENTES podem ser aprovadas.");
        }

        String just = (justificativa == null || justificativa.isBlank()) ? "Aprovada." : justificativa.trim();

        if (r.getCheckinToken() == null || r.getCheckinToken().isBlank()) {
            r.setCheckinToken(UUID.randomUUID().toString());
            r.setCheckinTokenGeradoEm(OffsetDateTime.now());
        }
        if (r.getCheckoutToken() == null || r.getCheckoutToken().isBlank()) {
            r.setCheckoutToken(UUID.randomUUID().toString());
            r.setCheckoutTokenGeradoEm(OffsetDateTime.now());
        }

        r.setStatus(StatusReserva.APROVADA);
        r.setJustificativa(just);
        r.setDataDecisao(LocalDateTime.now());
        reservaRepository.save(r);

        LocalDate de = r.getDataEvento();
        LocalDate ate = (r.getDataFim() != null ? r.getDataFim() : r.getDataEvento());

        List<Reserva> pendentes = reservaRepository.findPendentesSobrepostos(r.getId(), de, ate);

        for (Reserva p : pendentes) {
            if (conflitaPeriodo(r.getPeriodo(), p.getPeriodo())) {
                p.setStatus(StatusReserva.REPROVADA);
                p.setJustificativa(
                        "Reprovada automaticamente por conflito com reserva aprovada (ID " + r.getId() + "). Motivo: " + just
                );
                p.setDataDecisao(LocalDateTime.now());

                p.setCheckinToken(null);
                p.setCheckoutToken(null);
                p.setCheckinTokenGeradoEm(null);
                p.setCheckoutTokenGeradoEm(null);

                reservaRepository.save(p);

                // ✅ after-commit (e-mail reprovada automática)
                publishAfterCommit(new ReservaReprovadaEvent(p.getId()));
            }
        }

        // ✅ after-commit (e-mail aprovada)
        publishAfterCommit(new ReservaAprovadaEvent(r.getId()));

        return toResponse(r);
    }

    @Transactional
    public ReservaResponse reprovar(Long id, String justificativa, Authentication auth) {
        if (justificativa == null || justificativa.isBlank()) {
            throw new IllegalArgumentException("Justificativa é obrigatória para reprovação.");
        }

        Reserva r = buscarReservaParaTratamento(id, auth);

        if (r.getStatus() != StatusReserva.PENDENTE) {
            throw new IllegalArgumentException("Apenas solicitações PENDENTES podem ser reprovadas.");
        }

        r.setStatus(StatusReserva.REPROVADA);
        r.setJustificativa(justificativa.trim());
        r.setDataDecisao(LocalDateTime.now());

        r.setCheckinToken(null);
        r.setCheckoutToken(null);
        r.setCheckinTokenGeradoEm(null);
        r.setCheckoutTokenGeradoEm(null);

        r.setCheckinRealizadoEm(null);
        r.setCheckoutRealizadoEm(null);
        r.setCheckinRealizadoPor(null);
        r.setCheckoutRealizadoPor(null);
        r.setCheckinRespostasJson(null);
        r.setCheckoutRespostasJson(null);

        Reserva salva = reservaRepository.save(r);

        // ✅ after-commit (e-mail reprovada)
        publishAfterCommit(new ReservaReprovadaEvent(salva.getId()));

        return toResponse(salva);
    }

    private boolean conflitaPeriodo(Periodo existente, Periodo candidato) {
        if (existente == null || candidato == null) return true;
        if (existente == Periodo.INTEGRAL || candidato == Periodo.INTEGRAL) return true;
        return existente == candidato;
    }

    private Reserva buscarReservaParaTratamento(Long reservaId, Authentication auth) {
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Não autenticado.");
        }

        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada."));

        Set<String> authorities = auth.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());

        boolean isAdmin = hasAnyAuthority(authorities, "ROLE_ADMIN", "ADMIN");
        boolean trataAmbas = hasAnyAuthority(authorities, "ROLE_TRATA_AMBAS", "TRATA_AMBAS");
        boolean trataInterna = hasAnyAuthority(authorities, "ROLE_TRATA_INTERNA", "TRATA_INTERNA");
        boolean trataExterna = hasAnyAuthority(authorities, "ROLE_TRATA_EXTERNA", "TRATA_EXTERNA");

        if (isAdmin || trataAmbas) return reserva;
        if (reserva.getTipoSolicitacao() == TipoSolicitacao.INTERNA && trataInterna) return reserva;
        if (reserva.getTipoSolicitacao() == TipoSolicitacao.EXTERNA && trataExterna) return reserva;

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Seu perfil não tem permissão para tratar solicitações do tipo " + reserva.getTipoSolicitacao() + "."
        );
    }

    private boolean hasAnyAuthority(Set<String> authorities, String... any) {
        for (String authority : any) {
            if (authorities.contains(authority)) return true;
        }
        return false;
    }

    // -----------------------------
    // PUBLIC: CHECKIN/CHECKOUT (mantido)
    // -----------------------------
    @Transactional(readOnly = true)
    public ChecklistFormResponse publicGetCheckinForm(String token) {
        Reserva r = findByCheckinTokenOrThrow(token);

        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate primeiroDia = r.getDataEvento();

        boolean jaRespondido = r.getCheckinRealizadoEm() != null;
        boolean permitido = !hoje.isAfter(primeiroDia);
        String motivo = permitido ? null : "Check-in disponível somente até o dia do agendamento (" + fmt(primeiroDia) + ").";

        return new ChecklistFormResponse(
                "CHECKIN",
                permitido,
                permitido ? null : motivo,
                jaRespondido,
                resumoPublico(r),
                perguntasPadraoCheckin()
        );
    }

    @Transactional
    public ReservaResumoPublico publicSubmitCheckin(ChecklistSubmitRequest req) {
        Reserva r = findByCheckinTokenOrThrow(req.token());

        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate primeiroDia = r.getDataEvento();

        if (hoje.isAfter(primeiroDia)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Check-in disponível somente até o dia do agendamento (" + fmt(primeiroDia) + ")."
            );
        }
        if (r.getCheckinRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-in já foi respondido.");
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(req.respostas());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Respostas inválidas (JSON).", e);
        }

        r.setCheckinRespostasJson(json);
        r.setCheckinRealizadoEm(OffsetDateTime.now());
        r.setCheckinRealizadoPor(req.preenchidoPor());

        reservaRepository.save(r);

        return resumoPublico(r);
    }

    @Transactional(readOnly = true)
    public ChecklistFormResponse publicGetCheckoutForm(String token) {
        Reserva r = findByCheckoutTokenOrThrow(token);

        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate ultimoDia = (r.getDataFim() != null ? r.getDataFim() : r.getDataEvento());

        boolean jaRespondido = r.getCheckoutRealizadoEm() != null;
        boolean permitido = hoje.equals(ultimoDia);
        String motivo = permitido ? null : "Check-out disponível apenas no último dia do agendamento (" + fmt(ultimoDia) + ").";

        return new ChecklistFormResponse(
                "CHECKOUT",
                permitido,
                permitido ? null : motivo,
                jaRespondido,
                resumoPublico(r),
                perguntasPadraoCheckout()
        );
    }

    @Transactional
    public ReservaResumoPublico publicSubmitCheckout(ChecklistSubmitRequest req) {
        Reserva r = findByCheckoutTokenOrThrow(req.token());

        LocalDate hoje = LocalDate.now(ZONE_BR);
        LocalDate ultimoDia = (r.getDataFim() != null ? r.getDataFim() : r.getDataEvento());

        if (!hoje.equals(ultimoDia)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Check-out disponível apenas no último dia do agendamento (" + fmt(ultimoDia) + ")."
            );
        }
        if (r.getCheckoutRealizadoEm() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check-out já foi respondido.");
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(req.respostas());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Respostas inválidas (JSON).", e);
        }

        r.setCheckoutRespostasJson(json);
        r.setCheckoutRealizadoEm(OffsetDateTime.now());
        r.setCheckoutRealizadoPor(req.preenchidoPor());

        reservaRepository.save(r);

        return resumoPublico(r);
    }

    private Reserva findByCheckinTokenOrThrow(String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token é obrigatório.");
        }
        Reserva r = reservaRepository.findByCheckinToken(token.trim()).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de check-in inválido.");
        }
        if (r.getStatus() != StatusReserva.APROVADA) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reserva não está aprovada.");
        }
        return r;
    }

    private Reserva findByCheckoutTokenOrThrow(String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token é obrigatório.");
        }
        Reserva r = reservaRepository.findByCheckoutToken(token.trim()).orElse(null);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de check-out inválido.");
        }
        if (r.getStatus() != StatusReserva.APROVADA) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reserva não está aprovada.");
        }
        return r;
    }

    private List<ChecklistPergunta> perguntasPadraoCheckin() {
        return List.of(
                new ChecklistPergunta(
                        "ambiente_limpo",
                        "SIM_NAO",
                        "O ambiente está limpo e organizado?",
                        true,
                        List.of(
                                new ChecklistOpcao("SIM", "Sim"),
                                new ChecklistOpcao("NAO", "Não")
                        ),
                        null
                ),
                new ChecklistPergunta(
                        "itens_avariados",
                        "SIM_NAO",
                        "Há itens avariados antes do uso?",
                        true,
                        List.of(
                                new ChecklistOpcao("SIM", "Sim"),
                                new ChecklistOpcao("NAO", "Não")
                        ),
                        null
                ),
                new ChecklistPergunta(
                        "observacoes_checkin",
                        "TEXTO",
                        "Observações (se necessário)",
                        false,
                        null,
                        "Descreva detalhes relevantes..."
                )
        );
    }

    private List<ChecklistPergunta> perguntasPadraoCheckout() {
        return List.of(
                new ChecklistPergunta(
                        "ambiente_entregue_limpo",
                        "SIM_NAO",
                        "O ambiente foi entregue limpo e organizado?",
                        true,
                        List.of(
                                new ChecklistOpcao("SIM", "Sim"),
                                new ChecklistOpcao("NAO", "Não")
                        ),
                        null
                ),
                new ChecklistPergunta(
                        "dano_causado",
                        "SIM_NAO",
                        "Ocorreram danos durante o uso?",
                        true,
                        List.of(
                                new ChecklistOpcao("SIM", "Sim"),
                                new ChecklistOpcao("NAO", "Não")
                        ),
                        null
                ),
                new ChecklistPergunta(
                        "observacoes_checkout",
                        "TEXTO",
                        "Observações finais",
                        false,
                        null,
                        "Descreva detalhes relevantes..."
                )
        );
    }

    private ReservaResumoPublico resumoPublico(Reserva r) {
        LocalDate df = (r.getDataFim() != null ? r.getDataFim() : r.getDataEvento());

        return new ReservaResumoPublico(
                r.getId(),
                r.getResponsavel(),
                r.getInstituicao(),
                r.getEmail(),
                r.getTelefone(),
                r.getFinalidade(),
                fmt(r.getDataEvento()),
                fmt(df),
                (r.getPeriodo() != null ? r.getPeriodo().name() : "INTEGRAL"),
                (r.getStatus() != null ? r.getStatus().name() : "")
        );
    }

    private String fmt(LocalDate d) {
        if (d == null) return "—";
        return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String montarUrlApi(String path) {
        String base = backendBaseUrl == null ? "" : backendBaseUrl.trim();

        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }

        String normalizedPath = path.startsWith("/") ? path : "/" + path;

        if (base.endsWith("/api") && normalizedPath.startsWith("/api/")) {
            normalizedPath = normalizedPath.substring(4);
        }

        return base + normalizedPath;
    }

    private ReservaResponse toResponse(Reserva r) {

        String anexoUrl = null;
        String anexoNome = null;

        if (r.getAnexoPath() != null && !r.getAnexoPath().isBlank()) {
            anexoUrl = montarUrlApi("/api/reservas/" + r.getId() + "/anexo");
            anexoNome = r.getAnexoNome();
        }

        // ✅ URLs EXTERNAS corretas (portal)
        String checkinUrl = null;
        String checkoutUrl = null;

        if (r.getStatus() == StatusReserva.APROVADA) {
            if (r.getCheckinToken() != null) {
                checkinUrl = montarLinkCheckin(r.getCheckinToken());
            }
            if (r.getCheckoutToken() != null) {
                checkoutUrl = montarLinkCheckout(r.getCheckoutToken());
            }
        }

        return new ReservaResponse(
                r.getId(),
                r.getTipoSolicitacao(),
                r.getStatus(),
                r.getInstituicao(),
                r.getResponsavel(),
                r.getEmail(),
                r.getTelefone(),
                r.getFinalidade(),
                r.getDataEvento(),
                r.getDataFim(),
                r.getPeriodo() != null ? r.getPeriodo().name() : "INTEGRAL",
                r.getObservacoes(),
                anexoUrl,
                anexoNome,
                checkinUrl,
                checkoutUrl
        );
    }

    // Helpers para links no e-mail (usados pelo listener)
    public String montarLinkCheckin(String token) {
        return portalBaseUrl + "/externo/checkin?token=" + token;
    }

    public String montarLinkCheckout(String token) {
        return portalBaseUrl + "/externo/checkout?token=" + token;
    }
}
