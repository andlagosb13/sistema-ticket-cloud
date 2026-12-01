package cl.tickets.cloud.ticket;

import java.time.LocalDateTime;
import java.util.Map;

public record TicketResponse(
        Long id,
        String codigoTicket,
        String nombreEvento,
        String usuarioEmail,
        String asiento,
        Double precio,
        LocalDateTime fechaReserva,
        String estado,
        String s3Url,
        String descargaS3) {

    static TicketResponse desde(Ticket ticket) {
        String descargaS3 = ticket.getS3Url() == null
                ? null
                : "/api/tickets/" + ticket.getId() + "/descargar-s3";
        return new TicketResponse(ticket.getId(), ticket.getCodigoTicket(), ticket.getNombreEvento(),
                ticket.getUsuarioEmail(), ticket.getAsiento(), ticket.getPrecio(), ticket.getFechaReserva(),
                ticket.getEstado(), ticket.getS3Url(), descargaS3);
    }

    public record Comprobante(Long id, String s3Url, String descargaS3) {
    }

    public record Estadistica(String nombreEvento, long totalTickets, double ingresosTotales,
                              Map<String, Long> desglosePorEstado) {
    }
}
