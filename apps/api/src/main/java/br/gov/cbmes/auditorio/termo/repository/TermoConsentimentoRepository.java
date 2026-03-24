package br.gov.cbmes.auditorio.termo.repository;

import br.gov.cbmes.auditorio.termo.model.TermoConsentimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TermoConsentimentoRepository extends JpaRepository<TermoConsentimento, Long> {

    // ---------------------------------------------------------
    // PÚBLICO (já existia)
    // ---------------------------------------------------------
    Optional<TermoConsentimento> findFirstByAtivoOrderByCriadoEmDesc(Integer ativo);

    default Optional<TermoConsentimento> findAtivoMaisRecente() {
        return findFirstByAtivoOrderByCriadoEmDesc(1);
    }

    // ---------------------------------------------------------
    // ADMIN (CRUD)
    // ---------------------------------------------------------

    /**
     * Lista termos do mais recente para o mais antigo.
     * Observação: depende do campo "criadoEm" existir na entity.
     */
    List<TermoConsentimento> findAllByOrderByCriadoEmDesc();

    default List<TermoConsentimento> findAllOrderByMaisRecente() {
        return findAllByOrderByCriadoEmDesc();
    }

    /**
     * Garante regra: somente 1 termo ativo.
     * Desativa todos (seta ativo = 0) e depois o service ativa o selecionado.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TermoConsentimento t set t.ativo = 0 where t.ativo = 1")
    int desativarTodos();

    /**
     * Ativa o termo por id (seta ativo = 1).
     * Retorna quantidade de linhas afetadas (0 se não achou).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TermoConsentimento t set t.ativo = 1 where t.id = :id")
    int ativarPorId(@Param("id") Long id);
}
