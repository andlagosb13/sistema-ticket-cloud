package cl.tickets.cloud.ticket;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService tickets;

    public TicketController(TicketService tickets) {
        this.tickets = tickets;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> crear(@Valid @RequestBody TicketRequest.Crear solicitud) {
        TicketResponse ticket = tickets.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/tickets/" + ticket.id())).body(ticket);
    }

    @PostMapping("/cola")
    public ResponseEntity crearPorCola(@Valid @RequestBody TicketRequest.Crear solicitud) {
        return ResponseEntity.accepted().body(tickets.encolarCreacion(solicitud));
    }

    @PostMapping("/cola/error-prueba")
    public ResponseEntity simularErrorCola(@RequestBody Map<String, Object> payload) {
        tickets.publicarError("PRUEBA_MANUAL", "Evento de fallo enviado a cola de errores", payload);
        return ResponseEntity.accepted().body(Map.of(
                "estado", "DERIVADO_A_ERRORES",
                "cola", "tickets.errores.queue"));
    }

    @PostMapping("/{id}/s3")
    public TicketResponse.Comprobante subir(@PathVariable Long id) {
        return tickets.subirComprobante(id);
    }

    @GetMapping("/buscar")
    public List<TicketResponse> buscar(@RequestParam(required = false) String usuario,
                                       @RequestParam(required = false) String evento) {
        return tickets.buscar(usuario, evento);
    }

    @GetMapping("/{id}/descargar-s3")
    public ResponseEntity<byte[]> descargar(@PathVariable Long id) {
        TicketService.Archivo archivo = tickets.descargarComprobante(id);
        String disposition = ContentDisposition.attachment().filename(archivo.nombre()).build().toString();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(archivo.contenido());
    }

    @PutMapping("/{id}")
    public TicketResponse actualizar(@PathVariable Long id, @Valid @RequestBody TicketRequest.Actualizar solicitud) {
        return tickets.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        tickets.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/estadisticas")
    public List<TicketResponse.Estadistica> estadisticas() {
        return tickets.estadisticas();
    }
}