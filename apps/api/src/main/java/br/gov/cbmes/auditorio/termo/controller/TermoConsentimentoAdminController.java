package br.gov.cbmes.auditorio.termo.controller;

import br.gov.cbmes.auditorio.termo.model.TermoConsentimento;
import br.gov.cbmes.auditorio.termo.service.TermoConsentimentoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD administrativo do Termo de Consentimento.
 *
 * Observação de arquitetura:
 * - Este controller é "ADMIN" e não interfere no controller público (ativo).
 * - Mantém as rotas isoladas para o portal interno.
 */
@RestController
@RequestMapping(value = "/api/admin/termos/consentimento", produces = MediaType.APPLICATION_JSON_VALUE)
public class TermoConsentimentoAdminController {

    private final TermoConsentimentoService service;

    public TermoConsentimentoAdminController(TermoConsentimentoService service) {
        this.service = service;
    }

    // =====================================================
    // LISTAR / BUSCAR
    // =====================================================

    @GetMapping
    public List<TermoConsentimento> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public TermoConsentimento buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // =====================================================
    // CRIAR
    // =====================================================

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TermoConsentimento> criar(@Valid @RequestBody TermoConsentimentoCreateRequest body) {
        TermoConsentimento termo = new TermoConsentimento();

        // IMPORTANTE:
        // Sua entity TermoConsentimento tem @Id sem @GeneratedValue.
        // Então o ID PRECISA vir no POST (a menos que o banco gere via trigger/sequence).
        termo.setId(body.id());

        termo.setTitulo(body.titulo());
        termo.setConteudo(body.conteudo());
        termo.setVersao(body.versao());
        // ativo/criadoEm são controlados no service/entity (@PrePersist e regra do service)

        TermoConsentimento salvo = service.criar(termo);
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    // =====================================================
    // ATUALIZAR
    // =====================================================

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public TermoConsentimento atualizar(@PathVariable Long id, @Valid @RequestBody TermoConsentimentoUpdateRequest body) {
        TermoConsentimento dados = new TermoConsentimento();
        dados.setTitulo(body.titulo());
        dados.setConteudo(body.conteudo());
        dados.setVersao(body.versao());

        return service.atualizar(id, dados);
    }

    // =====================================================
    // ATIVAR (garante 1 único ativo)
    // =====================================================

    @PostMapping("/{id}/ativar")
    public ResponseEntity<Void> ativar(@PathVariable Long id) {
        service.ativar(id);
        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // EXCLUIR (bloqueia termo ativo)
    // =====================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // DTOs (mantidos no mesmo arquivo)
    // =====================================================

    public record TermoConsentimentoCreateRequest(
            @NotNull Long id,
            @NotBlank @Size(max = 255) String titulo,
            @NotBlank String conteudo,
            @NotBlank @Size(max = 50) String versao
    ) {}

    public record TermoConsentimentoUpdateRequest(
            @NotBlank @Size(max = 255) String titulo,
            @NotBlank String conteudo,
            @NotBlank @Size(max = 50) String versao
    ) {}
}
