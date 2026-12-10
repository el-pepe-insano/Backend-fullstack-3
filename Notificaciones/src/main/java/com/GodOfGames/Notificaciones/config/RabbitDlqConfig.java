package com.GodOfGames.Notificaciones.config;

import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fabrica de listeners para las Dead Letter Queues. A diferencia de la fabrica por defecto,
 * NO usa el conversor JSON: los mensajes de una DLQ pueden ser JSON invalido, y justamente
 * por eso estan ahi. Se lee el cuerpo crudo para poder registrarlo en el log.
 */
@Configuration
public class RabbitDlqConfig {

    public static final String DLQ_FACTORY = "dlqListenerContainerFactory";

    @Bean(name = DLQ_FACTORY)
    public SimpleRabbitListenerContainerFactory dlqListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setMessageConverter(new SimpleMessageConverter());
        return factory;
    }
}