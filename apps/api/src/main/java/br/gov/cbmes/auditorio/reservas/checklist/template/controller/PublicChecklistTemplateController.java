package br.gov.cbmes.auditorio.reservas.template.checklist.controller;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.service.ChecklistService;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/public/checklists", produces = MediaType.APPLICATION_JSON_VALUE)
public class PublicChecklistTemplateController {

    private final ChecklistService service;

    public PublicChecklistTemplateController(ChecklistService service) {
        this.service = service;
    }

    /**
     * Público: apenas consulta (leitura).
     * Se você quiser garantir "somente ativos", o ideal é o service já filtrar.
     */
    @GetMapping("/templates")
    public List<ChecklistTemplate> listarTemplates(@RequestParam @NotNull TipoChecklist tipo) {
        return service.listarTemplates(tipo);
    }

    @GetMapping("/templates/{id}")
    public ChecklistTemplate buscarTemplate(@PathVariable Long id) {
        return service.buscarTemplate(id);
    }
}
