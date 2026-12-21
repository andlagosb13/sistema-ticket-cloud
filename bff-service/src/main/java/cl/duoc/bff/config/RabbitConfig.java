package cl.duoc.bff.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String QUEUE_COMPRAS = "entradas.compras.queue";

    @Bean
    public Queue comprasQueue() {
        return new Queue(QUEUE_COMPRAS, true);
    }
}
