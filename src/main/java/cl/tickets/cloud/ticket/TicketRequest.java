package cl.tickets.cloud.ticket;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class TicketRequest {

    private TicketRequest() {
    }

    public record Crear(
            @NotBlank @Size(max = 200) String nombreEvento,
            @NotBlank @Email @Size(max = 254) String usuarioEmail,
            @NotBlank @Size(max = 80) String asiento,
            @NotNull @PositiveOrZero Double precio) {
    }

    public record Actualizar(
            @NotBlank @Size(max = 200) String nombreEvento,
            @NotBlank @Size(max = 80) String asiento,
            @NotNull @PositiveOrZero Double precio,
            @NotNull EstadoTicket estado) {
    }
}
