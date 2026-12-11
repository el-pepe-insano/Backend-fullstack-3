package com.GodOfGames.Notificaciones.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia RabbitMQ para comandos (tareas asincronas):
 * 3 flujos (email, ticket de cocina, factura), cada uno con su cola principal y su DLQ.
 * La misma clase existe en los servicios que publican o consumen, por eso las declaraciones son identicas.
 */
@Configuration
public class RabbitMQConfig {

    // Exchanges
    public static final String EXCHANGE_DIRECT = "cmd.direct";
    public static final String EXCHANGE_TOPIC = "cmd.topic";
    public static final String EXCHANGE_DLX = "cmd.dead.dlx";

    // Colas principales
    public static final String QUEUE_EMAIL = "q.cmd.email";
    public static final String QUEUE_KITCHEN = "q.cmd.kitchen";
    public static final String QUEUE_INVOICE = "q.cmd.invoice";

    // Dead Letter Queues
    public static final String DLQ_EMAIL = "q.cmd.email.dlq";
    public static final String DLQ_KITCHEN = "q.cmd.kitchen.dlq";
    public static final String DLQ_INVOICE = "q.cmd.invoice.dlq";

    // Routing keys
    public static final String RK_EMAIL = "email.send";
    public static final String RK_KITCHEN = "kitchen.ticket";
    public static final String RK_INVOICE = "invoice.gen";

    @Bean
    public DirectExchange cmdDirect() {
        return ExchangeBuilder.directExchange(EXCHANGE_DIRECT).durable(true).build();
    }

    @Bean
    public TopicExchange cmdTopic() {
        return ExchangeBuilder.topicExchange(EXCHANGE_TOPIC).durable(true).build();
    }

    @Bean
    public DirectExchange cmdDeadDlx() {
        return ExchangeBuilder.directExchange(EXCHANGE_DLX).durable(true).build();
    }

    // Colas principales (quorum: replicadas en el cluster). Si un mensaje es rechazado sin reencolar,
    // RabbitMQ lo reenvia al exchange cmd.dead.dlx con la routing key de su DLQ.
    @Bean
    public Queue queueEmail() {
        return QueueBuilder.durable(QUEUE_EMAIL).quorum().deadLetterExchange(EXCHANGE_DLX).deadLetterRoutingKey(DLQ_EMAIL).build();
    }

    @Bean
    public Queue queueKitchen() {
        return QueueBuilder.durable(QUEUE_KITCHEN).quorum().deadLetterExchange(EXCHANGE_DLX).deadLetterRoutingKey(DLQ_KITCHEN).build();
    }

    @Bean
    public Queue queueInvoice() {
        return QueueBuilder.durable(QUEUE_INVOICE).quorum().deadLetterExchange(EXCHANGE_DLX).deadLetterRoutingKey(DLQ_INVOICE).build();
    }

    @Bean
    public Queue dlqEmail() {
        return QueueBuilder.durable(DLQ_EMAIL).quorum().build();
    }

    @Bean
    public Queue dlqKitchen() {
        return QueueBuilder.durable(DLQ_KITCHEN).quorum().build();
    }

    @Bean
    public Queue dlqInvoice() {
        return QueueBuilder.durable(DLQ_INVOICE).quorum().build();
    }

    // Bindings en cmd.direct (routing key exacta)
    @Bean
    public Binding bindEmailDirect(Queue queueEmail, DirectExchange cmdDirect) {
        return BindingBuilder.bind(queueEmail).to(cmdDirect).with(RK_EMAIL);
    }

    @Bean
    public Binding bindKitchenDirect(Queue queueKitchen, DirectExchange cmdDirect) {
        return BindingBuilder.bind(queueKitchen).to(cmdDirect).with(RK_KITCHEN);
    }

    @Bean
    public Binding bindInvoiceDirect(Queue queueInvoice, DirectExchange cmdDirect) {
        return BindingBuilder.bind(queueInvoice).to(cmdDirect).with(RK_INVOICE);
    }

    // Bindings en cmd.topic (patrones: * = 1 palabra, # = 0..n palabras)
    @Bean
    public Binding bindEmailTopic(Queue queueEmail, TopicExchange cmdTopic) {
        return BindingBuilder.bind(queueEmail).to(cmdTopic).with("email.*");
    }

    @Bean
    public Binding bindKitchenTopic(Queue queueKitchen, TopicExchange cmdTopic) {
        return BindingBuilder.bind(queueKitchen).to(cmdTopic).with("kitchen.#");
    }

    @Bean
    public Binding bindInvoiceTopic(Queue queueInvoice, TopicExchange cmdTopic) {
        return BindingBuilder.bind(queueInvoice).to(cmdTopic).with("invoice.#");
    }

    // Bindings de las DLQ en cmd.dead.dlx
    @Bean
    public Binding bindDlqEmail(Queue dlqEmail, DirectExchange cmdDeadDlx) {
        return BindingBuilder.bind(dlqEmail).to(cmdDeadDlx).with(DLQ_EMAIL);
    }

    @Bean
    public Binding bindDlqKitchen(Queue dlqKitchen, DirectExchange cmdDeadDlx) {
        return BindingBuilder.bind(dlqKitchen).to(cmdDeadDlx).with(DLQ_KITCHEN);
    }

    @Bean
    public Binding bindDlqInvoice(Queue dlqInvoice, DirectExchange cmdDeadDlx) {
        return BindingBuilder.bind(dlqInvoice).to(cmdDeadDlx).with(DLQ_INVOICE);
    }

    // Los mensajes viajan como JSON. Spring Boot usa este bean en RabbitTemplate y en los listeners.
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}