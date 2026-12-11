package com.GodOfGames.Administrador.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Configuration
public class AdminClientsConfig {

    /** Cliente de administracion de Kafka (se cierra solo al apagar la aplicacion). */
    @Bean(destroyMethod = "close")
    public Admin kafkaAdminClient(@Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrap) {
        return Admin.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap,
                AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 10000,
                AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 15000));
    }

    /** Cliente HTTP para la API de management de RabbitMQ (solo lectura de colas, exchanges y bindings). */
    @Bean
    public RestClient rabbitManagementClient(@Value("${rabbitmq.management.url:http://localhost:15672}") String url,
                                             @Value("${spring.rabbitmq.username:guest}") String user,
                                             @Value("${spring.rabbitmq.password:guest}") String password) {
        return RestClient.builder().baseUrl(url).defaultHeaders(h -> h.setBasicAuth(user, password)).build();
    }
}