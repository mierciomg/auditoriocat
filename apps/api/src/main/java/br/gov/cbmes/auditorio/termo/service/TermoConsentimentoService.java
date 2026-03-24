package br.gov.cbmes.auditorio.termo.service;

import br.gov.cbmes.auditorio.termo.dto.TermoConsentimentoAtivoResponse;
import br.gov.cbmes.auditorio.termo.model.TermoConsentimento;
import br.gov.cbmes.auditorio.termo.repository.TermoConsentimentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TermoConsentimentoService {

    private final TermoConsentimentoRepository repo;

    public TermoConsentimentoService(TermoConsentimentoRepository repo) {
        this.repo = repo;
    }

    // =====================================================
    // PÚBLICO (já existia – NÃO QUEBRA)
    // =====================================================
    @Transactional(readOnly = true)
    public TermoConsentimentoAtivoResponse obterAtivo() {
        var termo = repo.findAtivoMaisRecente()
                .orElseThrow(() ->
                        new IllegalStateException("Nenhum termo de consentimento ativo cadastrado.")
                );

        return new TermoConsentimentoAtivoResponse(
                termo.getId(),
                termo.getTitulo(),
                termo.getConteudo(),
                termo.getVersao()
        );
    }

    // =====================================================
    // ADMIN – CRUD
    // =====================================================

    @Transactional(readOnly = true)
    public List<TermoConsentimento> listarTodos() {
        // usa o método já ordenado no repository (mais eficiente)
        return repo.findAllByOrderByCriadoEmDesc();
    }

    @Transactional(readOnly = true)
    public TermoConsentimento buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID do termo é obrigatório.");
        }

        return repo.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Termo de consentimento não encontrado.")
                );
    }

    /**
     * Novo termo nasce INATIVO por regra institucional.
     *
     * Importante:
     * sua entity TermoConsentimento tem @Id sem @GeneratedValue,
     * então o ID precisa existir (a menos que o banco gere via trigger/sequence).
     */
    @Transactional
    public TermoConsentimento criar(TermoConsentimento termo) {
        if (termo == null) {
            throw new IllegalArgumentException("Dados do termo são obrigatórios.");
        }
        if (termo.getId() == null) {
            throw new IllegalArgumentException("ID do termo é obrigatório (entity sem @GeneratedValue).");
        }

        termo.setAtivo(0);
        return repo.save(termo);
    }

    /**
     * Atualiza apenas título, conteúdo e versão.
     * Não altera status ativo/inativo nem criadoEm.
     */
    @Transactional
    public TermoConsentimento atualizar(Long id, TermoConsentimento dados) {
        if (id == null) {
            throw new IllegalArgumentException("ID do termo é obrigatório.");
        }
        if (dados == null) {
            throw new IllegalArgumentException("Dados do termo são obrigatórios.");
        }

        TermoConsentimento existente = buscarPorId(id);

        existente.setTitulo(dados.getTitulo());
        existente.setConteudo(dados.getConteudo());
        existente.setVersao(dados.getVersao());

        return repo.save(existente);
    }

    /**
     * Regra institucional:
     * - Sempre haverá no máximo 1 termo ativo.
     *
     * Implementação:
     * - desativa todos
     * - ativa o selecionado
     */
    @Transactional
    public void ativar(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID do termo é obrigatório para ativação.");
        }

        // garante que existe (mensagem amigável)
        buscarPorId(id);

        repo.desativarTodos();
        int linhas = repo.ativarPorId(id);

        if (linhas == 0) {
            throw new IllegalArgumentException("Termo de consentimento não encontrado para ativação.");
        }
    }

    /**
     * Regra:
     * - não pode excluir o termo ativo.
     */
    @Transactional
    public void excluir(Long id) {
        TermoConsentimento termo = buscarPorId(id);

        if (termo.isAtivo()) {
            throw new IllegalStateException("Não é permitido excluir o termo ativo.");
        }

        repo.delete(termo);
    }
}
