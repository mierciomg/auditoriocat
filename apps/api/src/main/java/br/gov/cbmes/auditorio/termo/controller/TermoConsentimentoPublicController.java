package br.gov.cbmes.auditorio.termo.controller;

import br.gov.cbmes.auditorio.termo.dto.TermoConsentimentoAtivoResponse;
import br.gov.cbmes.auditorio.termo.service.TermoConsentimentoService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller PÚBLICO:
 * - Usado pelo portal externo para obter o termo de consentimento ATIVO.
 * - Não se mistura com o CRUD administrativo (rotas /api/admin/...).
 */
@RestController
@RequestMapping(
        value = "/api/public/termos/consentimento",
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class TermoConsentimentoPublicController {

    private final TermoConsentimentoService service;

    public TermoConsentimentoPublicController(TermoConsentimentoService service) {
        this.service = service;
    }

    @GetMapping("/ativo")
    public ResponseEntity<TermoConsentimentoAtivoResponse> ativo() {
        return ResponseEntity.ok(service.obterAtivo());
    }
}
