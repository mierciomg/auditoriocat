package br.gov.cbmes.auditorio.admin.checklists;

import br.gov.cbmes.auditorio.admin.checklists.dto.ChecklistAdminView;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/checklists")
public class ChecklistAdminController {

    private final ChecklistAdminService service;

    public ChecklistAdminController(ChecklistAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<ChecklistAdminView> listar(
            @RequestParam String de,
            @RequestParam String ate,
            @RequestParam(required = false) TipoChecklist tipo,
            @RequestParam(required = false) Long reservaId,
            @RequestParam(required = false) String q
    ) {
        return service.listar(de, ate, tipo, reservaId, q);
    }
}
