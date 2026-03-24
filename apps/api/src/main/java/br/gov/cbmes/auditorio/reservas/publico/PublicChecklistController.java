package br.gov.cbmes.auditorio.reservas.publico;

import br.gov.cbmes.auditorio.reservas.dto.publico.ChecklistFormResponse;
import br.gov.cbmes.auditorio.reservas.dto.publico.ChecklistSubmitRequest;
import br.gov.cbmes.auditorio.reservas.dto.publico.ReservaResumoPublico;
import br.gov.cbmes.auditorio.reservas.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
public class PublicChecklistController {

    private final ReservaService reservaService;

    public PublicChecklistController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping(value = "/checkin", produces = MediaType.APPLICATION_JSON_VALUE)
    public ChecklistFormResponse getCheckin(@RequestParam("token") String token) {
        return reservaService.publicGetCheckinForm(token);
    }

    @PostMapping(value = "/checkin", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResumoPublico postCheckin(@Valid @RequestBody ChecklistSubmitRequest req) {
        return reservaService.publicSubmitCheckin(req);
    }

    @GetMapping(value = "/checkout", produces = MediaType.APPLICATION_JSON_VALUE)
    public ChecklistFormResponse getCheckout(@RequestParam("token") String token) {
        return reservaService.publicGetCheckoutForm(token);
    }

    @PostMapping(value = "/checkout", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResumoPublico postCheckout(@Valid @RequestBody ChecklistSubmitRequest req) {
        return reservaService.publicSubmitCheckout(req);
    }
}
