package br.gov.cbmes.auditorio.reservas;

import br.gov.cbmes.auditorio.reservas.dto.ReservaPageResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reservas")
public class ReservaAdminController {

    private final ReservaService reservaService;

    public ReservaAdminController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaPageResponse listar(
            @RequestParam(required = false) StatusReserva status,
            @RequestParam(required = false) TipoSolicitacao tipo,
            @RequestParam(required = false) Periodo periodo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return reservaService.listarPaginado(status, tipo, periodo, page, size);
    }
}
