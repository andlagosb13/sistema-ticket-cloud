package cl.tickets.cloud.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.queues.tickets}")
    private String ticketsQueueName;

    @Value("${app.rabbitmq.queues.errores}")
    private String erroresQueueName;

    @Value("${app.rabbitmq.routing-keys.tickets}")
    private String ticketsRoutingKey;

    @Value("${app.rabbitmq.routing-keys.errores}")
    private String erroresRoutingKey;

    @Bean
    DirectExchange ticketsExchange() {
        return new DirectExchange(exchangeName);
    }

    @Bean
    Queue ticketsQueue() {
        return new Queue(ticketsQueueName, true);
    }

    @Bean
    Queue erroresQueue() {
        return new Queue(erroresQueueName, true);
    }

    @Bean
    Binding bindingTickets(Queue ticketsQueue, DirectExchange ticketsExchange) {
        return BindingBuilder.bind(ticketsQueue).to(ticketsExchange).with(ticketsRoutingKey);
    }

    @Bean
    Binding bindingErrores(Queue erroresQueue, DirectExchange ticketsExchange) {
        return BindingBuilder.bind(erroresQueue).to(ticketsExchange).with(erroresRoutingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
