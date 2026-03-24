package br.gov.cbmes.auditorio.reservas.checklist.template.service;

import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistOption;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistQuestion;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.ChecklistTemplate;
import br.gov.cbmes.auditorio.reservas.checklist.template.model.TipoChecklist;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistOptionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistQuestionRepository;
import br.gov.cbmes.auditorio.reservas.checklist.template.repository.ChecklistTemplateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ChecklistService {

    private static final String SIM = "S";
    private static final String NAO = "N";

    private final ChecklistTemplateRepository templateRepo;
    private final ChecklistQuestionRepository questionRepo;
    private final ChecklistOptionRepository optionRepo;

    public ChecklistService(
            ChecklistTemplateRepository templateRepo,
            ChecklistQuestionRepository questionRepo,
            ChecklistOptionRepository optionRepo
    ) {
        this.templateRepo = templateRepo;
        this.questionRepo = questionRepo;
        this.optionRepo = optionRepo;
    }

    // =====================================================
    // TEMPLATES
    // =====================================================

    @Transactional(readOnly = true)
    public List<ChecklistTemplate> listarTemplates(TipoChecklist tipo) {
        return templateRepo.findByTipoChecklistOrderByCreatedAtDesc(tipo);
    }

    @Transactional(readOnly = true)
    public ChecklistTemplate buscarTemplate(Long id) {
        return templateRepo.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Template não encontrado."));
    }

    @Transactional
    public ChecklistTemplate criarTemplate(ChecklistTemplate t) {
        if (t.getTipoChecklist() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "tipoChecklist é obrigatório."
            );
        }
        t.setAtivo(NAO);
        return templateRepo.save(t);
    }

    @Transactional
    public ChecklistTemplate atualizarTemplate(Long id, ChecklistTemplate patch) {
        ChecklistTemplate atual = buscarTemplate(id);
        atual.setTitulo(patch.getTitulo());
        atual.setDescricao(patch.getDescricao());
        return templateRepo.save(atual);
    }

    @Transactional
    public void ativarTemplate(Long id) {
        // template alvo a ser ativado
        ChecklistTemplate alvo = buscarTemplate(id);

        // lista todos os templates do mesmo tipo (ordem desc por createdAt)
        List<ChecklistTemplate> templatesDoTipo =
                templateRepo.findByTipoChecklistOrderByCreatedAtDesc(alvo.getTipoChecklist());

        // ativa apenas o alvo e desativa os demais
        for (ChecklistTemplate t : templatesDoTipo) {
            t.setAtivo(t.getId().equals(alvo.getId()) ? SIM : NAO);
        }

        templateRepo.saveAll(templatesDoTipo);
    }

    @Transactional(readOnly = true)
    public ChecklistTemplate buscarAtivo(TipoChecklist tipo) {
        return templateRepo
                .findFirstByTipoChecklistAndAtivoOrderByCreatedAtDesc(tipo, SIM)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nenhum template ativo para " + tipo
                ));
    }

    // =====================================================
    // PERGUNTAS
    // =====================================================

    @Transactional(readOnly = true)
    public List<ChecklistQuestion> listarPerguntas(Long templateId) {
        // garante que o template existe
        buscarTemplate(templateId);

        return questionRepo.findByTemplateIdOrderByOrdemAscIdAsc(templateId);
    }

    @Transactional
    public ChecklistQuestion criarPergunta(Long templateId, ChecklistQuestion p) {
        ChecklistTemplate template = buscarTemplate(templateId);

        p.setTemplate(template);
        if (p.getAtivo() == null) p.setAtivo(SIM);
        if (p.getObrigatoria() == null) p.setObrigatoria(NAO);

        return questionRepo.save(p);
    }

    @Transactional
    public ChecklistQuestion atualizarPergunta(Long perguntaId, ChecklistQuestion patch) {
        ChecklistQuestion atual = questionRepo.findById(perguntaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Pergunta não encontrada."
                        ));

        atual.setTexto(patch.getTexto());
        atual.setDica(patch.getDica());
        atual.setTipoResposta(patch.getTipoResposta());
        atual.setObrigatoria(patch.getObrigatoria());
        atual.setOrdem(patch.getOrdem());
        atual.setAtivo(patch.getAtivo());

        return questionRepo.save(atual);
    }

    @Transactional
    public void excluirPergunta(Long perguntaId) {
        ChecklistQuestion pergunta = questionRepo.findById(perguntaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Pergunta não encontrada."
                        ));
        questionRepo.delete(pergunta);
    }

    // =====================================================
    // OPÇÕES
    // =====================================================

    @Transactional(readOnly = true)
    public List<ChecklistOption> listarOpcoes(Long perguntaId) {
        // garante que a pergunta existe
        questionRepo.findById(perguntaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Pergunta não encontrada."
                        ));

        return optionRepo.findByPerguntaIdOrderByOrdemAscIdAsc(perguntaId);
    }

    @Transactional
    public ChecklistOption criarOpcao(Long perguntaId, ChecklistOption o) {
        ChecklistQuestion pergunta = questionRepo.findById(perguntaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Pergunta não encontrada."
                        ));

        o.setPergunta(pergunta);
        if (o.getAtivo() == null) o.setAtivo(SIM);

        return optionRepo.save(o);
    }

    @Transactional
    public ChecklistOption atualizarOpcao(Long opcaoId, ChecklistOption patch) {
        ChecklistOption atual = optionRepo.findById(opcaoId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Opção não encontrada."
                        ));

        atual.setTexto(patch.getTexto());
        atual.setValor(patch.getValor());
        atual.setOrdem(patch.getOrdem());
        atual.setAtivo(patch.getAtivo());

        return optionRepo.save(atual);
    }

    @Transactional
    public void excluirOpcao(Long opcaoId) {
        ChecklistOption opcao = optionRepo.findById(opcaoId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Opção não encontrada."
                        ));
        optionRepo.delete(opcao);
    }
}
