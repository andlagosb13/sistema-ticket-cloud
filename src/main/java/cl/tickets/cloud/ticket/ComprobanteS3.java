package cl.tickets.cloud.ticket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
class ComprobanteS3 {

    private static final Logger LOG = LoggerFactory.getLogger(ComprobanteS3.class);
    private final S3Client s3;
    private final ObjectMapper mapper;
    private final String bucket;

    ComprobanteS3(S3Client s3, ObjectMapper mapper, @Value("${aws.s3.bucket}") String bucket) {
        this.s3 = s3;
        this.mapper = mapper;
        this.bucket = bucket;
    }

    String subir(Ticket ticket) {
        String key = "tickets/" + ticket.getCodigoTicket() + ".json";
        Detalle detalle = new Detalle(ticket.getId(), ticket.getCodigoTicket(), ticket.getNombreEvento(),
                ticket.getUsuarioEmail(), ticket.getAsiento(), ticket.getPrecio(), ticket.getFechaReserva(),
                ticket.getEstado());
        try {
            byte[] json = mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(detalle);
            s3.putObject(request -> request.bucket(bucket).key(key).contentType(MediaType.APPLICATION_JSON_VALUE),
                    RequestBody.fromBytes(json));
            return key;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("No se pudo generar el comprobante JSON", exception);
        } catch (SdkException exception) {
            throw errorS3("subir", exception);
        }
    }

    byte[] descargar(String key) {
        try {
            return s3.getObjectAsBytes(request -> request.bucket(bucket).key(key)).asByteArray();
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante no existe en S3");
            }
            throw errorS3("descargar", exception);
        } catch (SdkException exception) {
            throw errorS3("descargar", exception);
        }
    }

    void eliminar(String key) {
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(key));
        } catch (SdkException exception) {
            throw errorS3("eliminar", exception);
        }
    }

    private ResponseStatusException errorS3(String operacion, SdkException exception) {
        LOG.warn("Falló la operación de S3: {}", operacion, exception);
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "No se pudo " + operacion + " el comprobante en S3", exception);
    }

    private record Detalle(Long id, String codigoTicket, String nombreEvento, String usuarioEmail,
                           String asiento, Double precio, LocalDateTime fechaReserva, String estado) {
    }
}
