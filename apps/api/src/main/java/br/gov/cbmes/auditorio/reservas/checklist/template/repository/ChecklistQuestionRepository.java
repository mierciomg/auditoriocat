package br.gov.cbmes.auditorio.reservas.checklist.template.repository;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChecklistQuestionRepository extends JpaRepository<ChecklistQuestion, Long> {

    // usado em ChecklistPublicService e ChecklistService
    List<ChecklistQuestion> findByTemplateIdOrderByOrdemAscIdAsc(Long templateId);
}
