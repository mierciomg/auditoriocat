package br.gov.cbmes.auditorio.admin.usuario;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/usuarios")
public class UsuarioAdminController {

    private final UsuarioAdminService service;

    public UsuarioAdminController(UsuarioAdminService service) {
        this.service = service;
    }

    // =========================
    // PERFIS
    // =========================

    // GET /api/admin/usuarios/perfis
    @GetMapping(value = "/perfis", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<UsuarioAdminService.PerfilView> listarPerfisAtivos() {
        return service.listarPerfisAtivos();
    }

    // =========================
    // USUÁRIOS
    // =========================

    // GET /api/admin/usuarios?q=...
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<UsuarioAdminService.UsuarioAdminView> listar(
            @RequestParam(required = false) String q
    ) {
        return service.listar(q);
    }

    // POST /api/admin/usuarios
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> criar(@Valid @RequestBody UsuarioAdminService.UsuarioCreateRequest req) {
        Long id = service.criar(req);
        return ResponseEntity.ok(Map.of("ok", true, "id", id));
    }

    // PUT /api/admin/usuarios/{id}
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioAdminService.UsuarioUpdateRequest req
    ) {
        service.atualizar(id, req);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    // PUT /api/admin/usuarios/{id}/ativar
    @PutMapping(value = "/{id}/ativar", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> ativar(@PathVariable Long id) {
        service.ativar(id);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    // PUT /api/admin/usuarios/{id}/desativar
    @PutMapping(value = "/{id}/desativar", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    public record ResetSenhaRequest(String novaSenha) {}

    // PUT /api/admin/usuarios/{id}/reset-senha   body opcional { "novaSenha": "..." }
    @PutMapping(value = "/{id}/reset-senha", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> resetSenha(
            @PathVariable Long id,
            @RequestBody(required = false) ResetSenhaRequest body
    ) {
        String novaSenha = (body == null) ? null : body.novaSenha();
        service.resetSenha(id, novaSenha);
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
