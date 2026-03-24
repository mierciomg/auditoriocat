package br.gov.cbmes.auditorio.reservas.checklist.template.controller;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.*;
import br.gov.cbmes.auditorio.reservas.checklist.template.service.ChecklistService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping(
        value = {"/api/admin/checklists", "/api/checklists"},
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class AdminChecklistController {

    private static final String SIM = "S";
    private static final String NAO = "N";

    private final ChecklistService service;

    public AdminChecklistController(ChecklistService service) {
        this.service = service;
    }

    // =====================================================
    // TEMPLATES
    // =====================================================

    @GetMapping("/templates")
    public List<TemplateView> listarTemplates(@RequestParam TipoChecklist tipo) {
        return service.listarTemplates(tipo).stream().map(TemplateView::from).toList();
    }

    @GetMapping("/templates/{id}")
    public TemplateView buscarTemplate(@PathVariable Long id) {
        return TemplateView.from(service.buscarTemplate(id));
    }

    @PostMapping(value = "/templates", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TemplateView> criarTemplate(@Valid @RequestBody TemplateCreateRequest body) {
        ChecklistTemplate t = new ChecklistTemplate();
        t.setTipoChecklist(body.tipoChecklist());
        t.setTitulo(body.titulo());
        t.setDescricao(body.descricao());
        t.setAtivo(NAO);

        ChecklistTemplate salvo = service.criarTemplate(t);
        return ResponseEntity.status(HttpStatus.CREATED).body(TemplateView.from(salvo));
    }

    @PutMapping(value = "/templates/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public TemplateView atualizarTemplate(@PathVariable Long id, @Valid @RequestBody TemplateUpdateRequest body) {
        ChecklistTemplate patch = new ChecklistTemplate();
        patch.setTitulo(body.titulo());
        patch.setDescricao(body.descricao());
        return TemplateView.from(service.atualizarTemplate(id, patch));
    }

    @PostMapping("/templates/{id}/ativar")
    public ResponseEntity<Void> ativarTemplatePost(@PathVariable Long id) {
        service.ativarTemplate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/templates/{id}/ativar")
    public ResponseEntity<Void> ativarTemplatePatch(@PathVariable Long id) {
        service.ativarTemplate(id);
        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // PERGUNTAS
    // =====================================================

    @GetMapping("/templates/{templateId}/perguntas")
    public List<PerguntaView> listarPerguntas(@PathVariable Long templateId) {
        return service.listarPerguntas(templateId).stream().map(PerguntaView::from).toList();
    }

    @PostMapping(value = "/templates/{templateId}/perguntas", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PerguntaView> criarPergunta(
            @PathVariable Long templateId,
            @Valid @RequestBody PerguntaCreateRequest body
    ) {
        ChecklistQuestion p = new ChecklistQuestion();
        p.setTexto(body.texto());
        p.setDica(body.dica());

        // ✅ agora convertemos manualmente (evita 400 por enum inválido)
        p.setTipoResposta(normalizarTipoResposta(body.tipoResposta()));

        p.setObrigatoria(normalizarSN(body.obrigatoria()));
        p.setOrdem(body.ordem() != null ? body.ordem() : 1);
        p.setAtivo(SIM);

        ChecklistQuestion salvo = service.criarPergunta(templateId, p);
        return ResponseEntity.status(HttpStatus.CREATED).body(PerguntaView.from(salvo));
    }

    @PutMapping(value = "/perguntas/{perguntaId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PerguntaView atualizarPergunta(
            @PathVariable Long perguntaId,
            @Valid @RequestBody PerguntaUpdateRequest body
    ) {
        ChecklistQuestion patch = new ChecklistQuestion();
        patch.setTexto(body.texto());
        patch.setDica(body.dica());
        patch.setTipoResposta(normalizarTipoResposta(body.tipoResposta()));
        patch.setObrigatoria(normalizarSN(body.obrigatoria()));
        patch.setOrdem(body.ordem() != null ? body.ordem() : 1);
        patch.setAtivo(normalizarSN(body.ativo()));
        return PerguntaView.from(service.atualizarPergunta(perguntaId, patch));
    }

    @DeleteMapping("/perguntas/{perguntaId}")
    public ResponseEntity<Void> excluirPergunta(@PathVariable Long perguntaId) {
        service.excluirPergunta(perguntaId);
        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // OPÇÕES
    // =====================================================

    @GetMapping("/perguntas/{perguntaId}/opcoes")
    public List<OpcaoView> listarOpcoes(@PathVariable Long perguntaId) {
        return service.listarOpcoes(perguntaId).stream().map(OpcaoView::from).toList();
    }

    @PostMapping(value = "/perguntas/{perguntaId}/opcoes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OpcaoView> criarOpcao(
            @PathVariable Long perguntaId,
            @Valid @RequestBody OpcaoCreateRequest body
    ) {
        ChecklistOption o = new ChecklistOption();
        o.setTexto(body.texto());
        o.setValor(body.valor());
        o.setOrdem(body.ordem() != null ? body.ordem() : 1);
        o.setAtivo(SIM);

        ChecklistOption salvo = service.criarOpcao(perguntaId, o);
        return ResponseEntity.status(HttpStatus.CREATED).body(OpcaoView.from(salvo));
    }

    @PutMapping(value = "/opcoes/{opcaoId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public OpcaoView atualizarOpcao(
            @PathVariable Long opcaoId,
            @Valid @RequestBody OpcaoUpdateRequest body
    ) {
        ChecklistOption patch = new ChecklistOption();
        patch.setTexto(body.texto());
        patch.setValor(body.valor());
        patch.setOrdem(body.ordem() != null ? body.ordem() : 1);
        patch.setAtivo(normalizarSN(body.ativo()));
        return OpcaoView.from(service.atualizarOpcao(opcaoId, patch));
    }

    @DeleteMapping("/opcoes/{opcaoId}")
    public ResponseEntity<Void> excluirOpcao(@PathVariable Long opcaoId) {
        service.excluirOpcao(opcaoId);
        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // HELPERS
    // =====================================================

    private String normalizarSN(Object v) {
        if (v == null) return NAO;

        if (v instanceof String s) {
            String x = s.trim().toUpperCase();
            if (x.equals("S") || x.equals("N")) return x;
            if (x.equals("TRUE") || x.equals("SIM") || x.equals("YES") || x.equals("1")) return SIM;
            if (x.equals("FALSE") || x.equals("NAO") || x.equals("NÃO") || x.equals("NO") || x.equals("0")) return NAO;
            return NAO;
        }

        if (v instanceof Boolean b) return b ? SIM : NAO;
        if (v instanceof Number n) return n.intValue() != 0 ? SIM : NAO;

        return NAO;
    }

    private TipoRespostaChecklist normalizarTipoResposta(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tipoResposta é obrigatório.");
        }

        String x = raw.trim().toUpperCase()
                .replace("-", "_")
                .replace(" ", "_")
                // remove acentos para evitar SIM_NÃO
                .replace("Ã", "A").replace("Á", "A").replace("À", "A").replace("Â", "A")
                .replace("É", "E").replace("Ê", "E")
                .replace("Í", "I")
                .replace("Ó", "O").replace("Ô", "O").replace("Õ", "O")
                .replace("Ú", "U")
                .replace("Ç", "C");

        // aliases -> valor do enum (Oracle: SIM_NAO / TEXTO / MULTIPLA_ESCOLHA)
        final java.util.Map<String, String> map = java.util.Map.ofEntries(
                // TEXTO
                java.util.Map.entry("TEXT", "TEXTO"),
                java.util.Map.entry("TEXTO", "TEXTO"),
                java.util.Map.entry("CAMPO_TEXTO", "TEXTO"),
                java.util.Map.entry("INPUT", "TEXTO"),

                // SIM_NAO (unica escolha / radio)
                java.util.Map.entry("SIMNAO", "SIM_NAO"),
                java.util.Map.entry("SIM_NAO", "SIM_NAO"),
                java.util.Map.entry("YES_NO", "SIM_NAO"),
                java.util.Map.entry("RADIO", "SIM_NAO"),
                java.util.Map.entry("RADIOBUTTON", "SIM_NAO"),
                java.util.Map.entry("RADIO_BUTTON", "SIM_NAO"),
                java.util.Map.entry("SINGLE_CHOICE", "SIM_NAO"),
                java.util.Map.entry("UNICA_ESCOLHA", "SIM_NAO"),
                java.util.Map.entry("UNICA_OPCAO", "SIM_NAO"),

                // MULTIPLA_ESCOLHA (checkbox)
                java.util.Map.entry("MULTIPLA_ESCOLHA", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("MULTIPLAS_ESCOLHAS", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("MULTIPLA", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("MULTI", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("MULTIPLE", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("MULTIPLE_CHOICE", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("CHECKBOX", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("CHECK_BOX", "MULTIPLA_ESCOLHA"),
                java.util.Map.entry("CHECK_BOXES", "MULTIPLA_ESCOLHA")
        );

        String normalized = map.getOrDefault(x, x);

        try {
            return TipoRespostaChecklist.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "tipoResposta inválido: '" + raw + "'. Valores aceitos: " +
                            java.util.Arrays.toString(TipoRespostaChecklist.values())
            );
        }
    }





    // =====================================================
    // VIEWS (DTO)
    // =====================================================

    public record TemplateView(
            Long id,
            TipoChecklist tipoChecklist,
            String titulo,
            String descricao,
            String ativo
    ) {
        public static TemplateView from(ChecklistTemplate t) {
            return new TemplateView(t.getId(), t.getTipoChecklist(), t.getTitulo(), t.getDescricao(), t.getAtivo());
        }
    }

    public record PerguntaView(
            Long id,
            Long templateId,
            String texto,
            String dica,
            TipoRespostaChecklist tipoResposta,
            String obrigatoria,
            Integer ordem,
            String ativo
    ) {
        public static PerguntaView from(ChecklistQuestion p) {
            return new PerguntaView(
                    p.getId(),
                    (p.getTemplate() != null ? p.getTemplate().getId() : null),
                    p.getTexto(),
                    p.getDica(),
                    p.getTipoResposta(),
                    p.getObrigatoria(),
                    p.getOrdem(),
                    p.getAtivo()
            );
        }
    }

    public record OpcaoView(
            Long id,
            Long perguntaId,
            String texto,
            String valor,
            Integer ordem,
            String ativo
    ) {
        public static OpcaoView from(ChecklistOption o) {
            return new OpcaoView(
                    o.getId(),
                    (o.getPergunta() != null ? o.getPergunta().getId() : null),
                    o.getTexto(),
                    o.getValor(),
                    o.getOrdem(),
                    o.getAtivo()
            );
        }
    }

    // =====================================================
    // REQUESTS
    // =====================================================

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TemplateCreateRequest(
            @NotNull TipoChecklist tipoChecklist,
            @NotBlank @Size(max = 120) String titulo,
            @Size(max = 500) String descricao
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TemplateUpdateRequest(
            @NotBlank @Size(max = 120) String titulo,
            @Size(max = 500) String descricao
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PerguntaCreateRequest(
            @NotBlank @Size(max = 300) String texto,
            @Size(max = 300) String dica,
            @NotBlank String tipoResposta,   // ✅ agora é String
            Object obrigatoria,
            Integer ordem
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PerguntaUpdateRequest(
            @NotBlank @Size(max = 300) String texto,
            @Size(max = 300) String dica,
            @NotBlank String tipoResposta,   // ✅ agora é String
            Object obrigatoria,
            Integer ordem,
            Object ativo
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OpcaoCreateRequest(
            @NotBlank @Size(max = 120) String texto,
            @NotBlank @Size(max = 60) String valor,
            Integer ordem
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OpcaoUpdateRequest(
            @NotBlank @Size(max = 120) String texto,
            @NotBlank @Size(max = 60) String valor,
            Integer ordem,
            Object ativo
    ) {}
}
