package com.GodOfGames.Usuarios.Z.config;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class SqsConfigTest {

    @Test
    void sqsTemplateSeConstruyeConElClienteRecibido() {
        SqsAsyncClient cliente = mock(SqsAsyncClient.class);

        SqsTemplate template = new SqsConfig().sqsTemplate(cliente);

        assertNotNull(template);
    }

    @Test
    void nombreDeColaNoTienePuntos() {
        assertEquals("recuperacion-contrasena", SqsConfig.QUEUE_RECUPERACION);
    }
}
