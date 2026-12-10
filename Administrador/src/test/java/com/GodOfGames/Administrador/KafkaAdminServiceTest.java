package com.GodOfGames.Administrador;

import com.GodOfGames.Administrador.exceptions.AdminOperationException;
import com.GodOfGames.Administrador.services.KafkaAdminService;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.internals.KafkaFutureImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class KafkaAdminServiceTest {

    private final Admin admin = mock(Admin.class);
    private final KafkaAdminService service = new KafkaAdminService(admin);

    @Test
    void listaLosTopicsOrdenados() {
        ListTopicsResult r = mock(ListTopicsResult.class);
        when(r.names()).thenReturn(KafkaFuture.completedFuture(Set.of("b", "a")));
        when(admin.listTopics()).thenReturn(r);
        assertEquals(List.of("a", "b"), service.listarTopics());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void creaTopicConConfiguracion() {
        CreateTopicsResult r = mock(CreateTopicsResult.class);
        when(r.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(admin.createTopics(any(Collection.class))).thenReturn(r);
        service.crearTopic("t1", 3, (short) 3, Map.of("retention.ms", "60000"));
        ArgumentCaptor<Collection<NewTopic>> captor = ArgumentCaptor.forClass((Class) Collection.class);
        verify(admin).createTopics(captor.capture());
        NewTopic t = captor.getValue().iterator().next();
        assertEquals("t1", t.name());
        assertEquals(3, t.numPartitions());
        assertEquals("60000", t.configs().get("retention.ms"));
    }

    @Test
    void topicExistenteDevuelve409() {
        CreateTopicsResult r = mock(CreateTopicsResult.class);
        KafkaFutureImpl<Void> fallo = new KafkaFutureImpl<>();
        fallo.completeExceptionally(new TopicExistsException("ya existe"));
        when(r.all()).thenReturn(fallo);
        when(admin.createTopics(any(Collection.class))).thenReturn(r);
        AdminOperationException e = assertThrows(AdminOperationException.class,
                () -> service.crearTopic("t1", 3, (short) 3, null));
        assertEquals(409, e.getStatus());
    }

    @Test
    void validaDatosObligatorios() {
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.crearTopic(" ", 3, (short) 3, null)).getStatus());
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.crearTopic("t", 0, (short) 3, null)).getStatus());
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.actualizarConfiguracion("t", Map.of())).getStatus());
        assertEquals(400, assertThrows(AdminOperationException.class, () -> service.aumentarParticiones("t", 0)).getStatus());
    }

    @Test
    void borraTopic() {
        DeleteTopicsResult r = mock(DeleteTopicsResult.class);
        when(r.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(admin.deleteTopics(any(Collection.class))).thenReturn(r);
        service.borrarTopic("t1");
        verify(admin).deleteTopics(List.of("t1"));
    }
}