package cl.tickets.cloud.ticket;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository tickets;
    private final ComprobanteS3 comprobantes;

    TicketService(TicketRepository tickets, ComprobanteS3 comprobantes) {
        this.tickets = tickets;
        this.comprobantes = comprobantes;
    }

    @Transactional
    public TicketResponse crear(TicketRequest.Crear solicitud) {
        validarPrecio(solicitud.precio());
        LocalDateTime fecha = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Ticket ticket = new Ticket(solicitud.nombreEvento(), solicitud.usuarioEmail(), solicitud.asiento(),
                solicitud.precio(), fecha);
        return TicketResponse.desde(tickets.save(ticket));
    }

    public List<TicketResponse> buscar(String usuario, String evento) {
        return tickets.buscar(normalizarFiltro(usuario), normalizarFiltro(evento)).stream()
                .map(TicketResponse::desde)
                .toList();
    }

    @Transactional
    public TicketResponse actualizar(Long id, TicketRequest.Actualizar solicitud) {
        validarPrecio(solicitud.precio());
        Ticket ticket = buscarParaEscritura(id);
        ticket.actualizar(solicitud.nombreEvento(), solicitud.asiento(), solicitud.precio(), solicitud.estado());
        return TicketResponse.desde(ticket);
    }

    @Transactional
    public TicketResponse.Comprobante subirComprobante(Long id) {
        Ticket ticket = buscarParaEscritura(id);
        ticket.registrarComprobante(comprobantes.subir(ticket));
        TicketResponse respuesta = TicketResponse.desde(ticket);
        return new TicketResponse.Comprobante(id, respuesta.s3Url(), respuesta.descargaS3());
    }

    public Archivo descargarComprobante(Long id) {
        Ticket ticket = tickets.findById(id).orElseThrow(TicketService::ticketNoEncontrado);
        if (ticket.getS3Url() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El ticket no tiene comprobante en S3");
        }
        return new Archivo("ticket-" + ticket.getCodigoTicket() + ".json",
                comprobantes.descargar(ticket.getS3Url()));
    }

    @Transactional
    public void eliminar(Long id) {
        Ticket ticket = buscarParaEscritura(id);
        if (ticket.getS3Url() != null) {
            comprobantes.eliminar(ticket.getS3Url());
        }
        tickets.delete(ticket);
    }

    public List<TicketResponse.Estadistica> estadisticas() {
        Map<String, List<TicketRepository.VentasPorEstado>> porEvento = new LinkedHashMap<>();
        for (TicketRepository.VentasPorEstado fila : tickets.ventasPorEstado()) {
            porEvento.computeIfAbsent(fila.getNombreEvento(), evento -> new ArrayList<>()).add(fila);
        }
        return porEvento.entrySet().stream()
                .map(evento -> resumen(evento.getKey(), evento.getValue()))
                .toList();
    }

    private TicketResponse.Estadistica resumen(String evento, List<TicketRepository.VentasPorEstado> filas) {
        Map<String, Long> desglose = new LinkedHashMap<>();
        long total = 0;
        double ingresos = 0;
        for (TicketRepository.VentasPorEstado fila : filas) {
            desglose.put(fila.getEstado(), fila.getTotalTickets());
            total += fila.getTotalTickets();
            ingresos += fila.getIngresos();
        }
        return new TicketResponse.Estadistica(evento, total, ingresos, desglose);
    }

    private Ticket buscarParaEscritura(Long id) {
        return tickets.buscarParaEscritura(id).orElseThrow(TicketService::ticketNoEncontrado);
    }

    private static ResponseStatusException ticketNoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket inexistente");
    }

    private static String normalizarFiltro(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private static void validarPrecio(double precio) {
        if (!Double.isFinite(precio) || precio < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio debe ser finito y no negativo");
        }
    }

    public record Archivo(String nombre, byte[] contenido) {
    }
}
