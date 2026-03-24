package br.gov.cbmes.auditorio.reservas.checklist.template.repository;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChecklistTemplateRepository extends JpaRepository<ChecklistTemplate, Long> {

    // usado no ChecklistService (linha ~44)
    List<ChecklistTemplate> findByTipoChecklistOrderByCreatedAtDesc(TipoChecklist tipoChecklist);

    // usado no ChecklistService (linha ~93)
    Optional<ChecklistTemplate> findFirstByTipoChecklistAndAtivoOrderByCreatedAtDesc(TipoChecklist tipoChecklist, String ativo);
}
