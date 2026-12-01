package cl.tickets.cloud.ticket;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tickets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 36)
    private String codigoTicket;

    @Column(nullable = false, length = 200)
    private String nombreEvento;

    @Column(nullable = false, updatable = false, length = 254)
    private String usuarioEmail;

    @Column(nullable = false, length = 80)
    private String asiento;

    @Column(nullable = false)
    private Double precio;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaReserva;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(length = 1024)
    private String s3Url;

    Ticket(String nombreEvento, String usuarioEmail, String asiento, Double precio, LocalDateTime fechaReserva) {
        actualizar(nombreEvento, asiento, precio, EstadoTicket.ACTIVO);
        this.codigoTicket = UUID.randomUUID().toString();
        this.usuarioEmail = usuarioEmail.strip();
        this.fechaReserva = fechaReserva;
    }

    void actualizar(String nombreEvento, String asiento, Double precio, EstadoTicket estado) {
        this.nombreEvento = nombreEvento.strip();
        this.asiento = asiento.strip();
        this.precio = precio;
        this.estado = estado.name();
    }

    void registrarComprobante(String key) {
        this.s3Url = key;
    }
}
