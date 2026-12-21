package cl.duoc.bff.controller;

import cl.duoc.bff.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/bff")
public class BffController {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public BffController(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/health")
    public ResponseEntity health() {
        return ResponseEntity.ok(Map.of(
                "service", "bff-service",
                "status", "UP"
        ));
    }

    // Endpoint 1: PRODUCTOR - Calcula el total y publica el mensaje en RabbitMQ
    @PostMapping("/compras")
    public ResponseEntity producirCompra(@RequestBody Map<String, Object> request) {
        try {
            String nombreEvento = String.valueOf(request.getOrDefault("nombreEvento", "Evento General"));
            String fechaEvento = String.valueOf(request.getOrDefault("fechaEvento", "2026-12-30"));
            int cantidad = Integer.parseInt(String.valueOf(request.getOrDefault("cantidad", 1)));
            double precioUnitario = Double.parseDouble(String.valueOf(request.getOrDefault("precioUnitario", 0)));
            double total = cantidad * precioUnitario;

            Map<String, Object> resumen = new LinkedHashMap<>();
            resumen.put("nombreEvento", nombreEvento);
            resumen.put("fechaEvento", fechaEvento);
            resumen.put("cantidad", cantidad);
            resumen.put("precioUnitario", precioUnitario);
            resumen.put("total", total);

            String payloadJson = objectMapper.writeValueAsString(resumen);
            rabbitTemplate.convertAndSend(RabbitConfig.QUEUE_COMPRAS, payloadJson);

            return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                    "mensaje", "Compra enviada correctamente a la cola RabbitMQ",
                    "cola", RabbitConfig.QUEUE_COMPRAS,
                    "resumen", resumen
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "No se pudo procesar la solicitud de compra",
                    "detalle", e.getMessage()
            ));
        }
    }

    // Endpoint 2: CONSUMIDOR - Obtiene y consume el siguiente mensaje de la cola RabbitMQ
    @GetMapping("/compras/consumir")
    public ResponseEntity consumirCompra() {
        Object mensaje = rabbitTemplate.receiveAndConvert(RabbitConfig.QUEUE_COMPRAS);
        if (mensaje == null) {
            return ResponseEntity.ok(Map.of(
                    "cola", RabbitConfig.QUEUE_COMPRAS,
                    "mensaje", "No hay compras pendientes en la cola"
            ));
        }
        return ResponseEntity.ok(Map.of(
                "cola", RabbitConfig.QUEUE_COMPRAS,
                "mensajeConsumido", mensaje.toString()
        ));
    }
}
