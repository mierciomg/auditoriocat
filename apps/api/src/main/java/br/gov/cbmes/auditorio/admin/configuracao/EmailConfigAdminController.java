package br.gov.cbmes.auditorio.admin.configuracao;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/admin/configuracoes/email", produces = MediaType.APPLICATION_JSON_VALUE)
public class EmailConfigAdminController {

    private final EmailConfigService service;

    public EmailConfigAdminController(EmailConfigService service) {
        this.service = service;
    }

    @GetMapping
    public EmailConfigResponse carregar() {
        return service.loadForAdmin();
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public EmailConfigResponse salvar(@Valid @RequestBody EmailConfigUpdateRequest request, Authentication authentication) {
        String updatedBy = authentication != null ? authentication.getName() : "sistema";
        return service.save(request, updatedBy);
    }
}
