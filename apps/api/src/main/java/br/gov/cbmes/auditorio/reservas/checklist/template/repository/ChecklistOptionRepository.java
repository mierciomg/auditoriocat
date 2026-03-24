package br.gov.cbmes.auditorio.reservas.checklist.template.repository;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChecklistOptionRepository extends JpaRepository<ChecklistOption, Long> {

    // usado em ChecklistPublicService e ChecklistService
    List<ChecklistOption> findByPerguntaIdOrderByOrdemAscIdAsc(Long perguntaId);
}
