package br.gov.cbmes.auditorio.reservas;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query("""
        select r
          from Reserva r
         where (:status is null or r.status = :status)
           and (:tipo is null or r.tipoSolicitacao = :tipo)
           and (:periodo is null or r.periodo = :periodo)
    """)
    Page<Reserva> findByFiltros(@Param("status") StatusReserva status,
                                @Param("tipo") TipoSolicitacao tipo,
                                @Param("periodo") Periodo periodo,
                                Pageable pageable);

    // Para o calendário (intervalo)
    @Query("""
        select r
          from Reserva r
         where (r.dataEvento <= :ate)
           and (coalesce(r.dataFim, r.dataEvento) >= :de)
         order by r.dataEvento asc, r.periodo asc
    """)
    List<Reserva> findByIntervalo(@Param("de") LocalDate de, @Param("ate") LocalDate ate);

    // Pendentes que sobrepõem intervalo (para conflito ao APROVAR)
    @Query("""
        select r
          from Reserva r
         where r.status = br.gov.cbmes.auditorio.reservas.StatusReserva.PENDENTE
           and r.id <> :idAprovada
           and (r.dataEvento <= :ate)
           and (coalesce(r.dataFim, r.dataEvento) >= :de)
    """)
    List<Reserva> findPendentesSobrepostos(@Param("idAprovada") Long idAprovada,
                                           @Param("de") LocalDate de,
                                           @Param("ate") LocalDate ate);

    // Aprovadas que sobrepõem intervalo (para bloquear nova solicitação)
    @Query("""
        select r
          from Reserva r
         where r.status = br.gov.cbmes.auditorio.reservas.StatusReserva.APROVADA
           and (r.dataEvento <= :ate)
           and (coalesce(r.dataFim, r.dataEvento) >= :de)
    """)
    List<Reserva> findAprovadasSobrepostas(@Param("de") LocalDate de,
                                           @Param("ate") LocalDate ate);

    // =====================================================
    // CHECK-IN / CHECK-OUT por token (links públicos)
    // =====================================================

    @Query("select r from Reserva r where r.checkinToken = :token")
    Optional<Reserva> findByCheckinToken(@Param("token") String token);

    @Query("select r from Reserva r where r.checkoutToken = :token")
    Optional<Reserva> findByCheckoutToken(@Param("token") String token);

    List<Reserva> findByDataEventoBetween(LocalDate de, LocalDate ate);

    @Query("""
        select r
          from Reserva r
         where r.checkinRealizadoEm is not null
            or r.checkoutRealizadoEm is not null
    """)
    List<Reserva> findWithChecklistRespondido();
}
