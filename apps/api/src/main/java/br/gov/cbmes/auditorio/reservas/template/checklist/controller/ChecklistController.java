package br.gov.cbmes.auditorio.reservas.template.checklist.controller;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.FormResponse;
import br.gov.cbmes.auditorio.reservas.template.checklist.dto.PublicChecklistDtos.SubmitRequest;
import br.gov.cbmes.auditorio.reservas.template.checklist.service.PublicChecklistService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/public/checklists", produces = MediaType.APPLICATION_JSON_VALUE)
public class ChecklistController {

    private final PublicChecklistService service;

    public ChecklistController(PublicChecklistService service) {
        this.service = service;
    }

    @GetMapping("/form")
    public FormResponse carregarFormulario(
            @RequestParam TipoChecklist tipo,
            @RequestParam @NotBlank String token
    ) {
        return service.carregarFormulario(tipo, token);
    }

    @PostMapping(value = "/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> enviarRespostas(
            @RequestParam TipoChecklist tipo,
            @RequestParam @NotBlank String token,
            @Valid @RequestBody SubmitRequest body
    ) {
        service.salvarRespostas(tipo, token, body);
        return ResponseEntity.noContent().build();
    }
}
