package cl.tickets.cloud.evento;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoRepository eventoRepository;
    private final CompraRepository compraRepository;

    public EventoController(EventoRepository eventoRepository, CompraRepository compraRepository) {
        this.eventoRepository = eventoRepository;
        this.compraRepository = compraRepository;
    }

    @GetMapping
    public List<Evento> listarEventos() {
        return eventoRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Evento> crearEvento(@RequestBody Evento evento) {
        Evento guardado = eventoRepository.save(evento);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    @PostMapping("/{eventoId}/compras")
    public ResponseEntity<?> registrarCompra(@PathVariable Long eventoId, @RequestBody Map<String, Integer> body) {
        Integer cantidad = body.get("cantidad");
        if (cantidad == null || cantidad <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "La cantidad debe ser mayor a 0"));
        }

        Evento evento = eventoRepository.findById(eventoId).orElse(null);
        if (evento == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Evento no encontrado"));
        }

        if (evento.getStockDisponible() < cantidad) {
            return ResponseEntity.badRequest().body(Map.of("error", "Stock insuficiente"));
        }

        BigDecimal total = evento.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidad));

        evento.setStockDisponible(evento.getStockDisponible() - cantidad);
        eventoRepository.save(evento);

        Compra compra = new Compra();
        compra.setEvento(evento);
        compra.setCantidad(cantidad);
        compra.setPrecioUnitario(evento.getPrecioUnitario());
        compra.setTotal(total);

        Compra guardada = compraRepository.save(compra);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardada);
    }

    @GetMapping("/resumen")
    public Map<String, Object> obtenerResumen() {
        List<Compra> compras = compraRepository.findAll();
        int totalEntradasVendidas = compras.stream().mapToInt(Compra::getCantidad).sum();
        BigDecimal recaudacionTotal = compras.stream()
                .map(Compra::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("totalEventos", eventoRepository.count());
        resumen.put("totalCompras", compras.size());
        resumen.put("totalEntradasVendidas", totalEntradasVendidas);
        resumen.put("recaudacionTotal", recaudacionTotal);
        return resumen;
    }
}