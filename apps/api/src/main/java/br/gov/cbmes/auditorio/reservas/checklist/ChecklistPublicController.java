package br.gov.cbmes.auditorio.reservas.checklist;

import br.gov.cbmes.auditorio.reservas.checklist.dto.ChecklistPublicView;
import br.gov.cbmes.auditorio.reservas.checklist.dto.ChecklistSubmitRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        value = { "/api/public", "/api/public/checklists" },
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class ChecklistPublicController {

    private final ChecklistPublicService service;

    public ChecklistPublicController(ChecklistPublicService service) {
        this.service = service;
    }

    // VIEW
    @GetMapping("/checkin/{token}")
    public ChecklistPublicView abrirCheckin(@PathVariable @NotBlank String token) {
        return service.abrirCheckin(token);
    }

    @GetMapping("/checkout/{token}")
    public ChecklistPublicView abrirCheckout(@PathVariable @NotBlank String token) {
        return service.abrirCheckout(token);
    }

    // SUBMIT
    @PostMapping(value = "/checkin/{token}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> responderCheckin(
            @PathVariable @NotBlank String token,
            @Valid @RequestBody ChecklistSubmitRequest body
    ) {
        service.responderCheckin(token, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/checkout/{token}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> responderCheckout(
            @PathVariable @NotBlank String token,
            @Valid @RequestBody ChecklistSubmitRequest body
    ) {
        service.responderCheckout(token, body);
        return ResponseEntity.noContent().build();
    }
}
