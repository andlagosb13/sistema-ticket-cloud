package cl.tickets.cloud.ticket;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> buscarParaEscritura(@Param("id") Long id);

    @Query("""
            select t from Ticket t
            where (:usuario is null or lower(t.usuarioEmail) = lower(:usuario))
              and (:evento is null or lower(t.nombreEvento) = lower(:evento))
            order by t.id
            """)
    List<Ticket> buscar(@Param("usuario") String usuario, @Param("evento") String evento);

    @Query("""
            select t.nombreEvento as nombreEvento, t.estado as estado,
                   count(t) as totalTickets, sum(t.precio) as ingresos
            from Ticket t
            group by t.nombreEvento, t.estado
            order by t.nombreEvento, t.estado
            """)
    List<VentasPorEstado> ventasPorEstado();

    interface VentasPorEstado {
        String getNombreEvento();
        String getEstado();
        long getTotalTickets();
        double getIngresos();
    }
}
