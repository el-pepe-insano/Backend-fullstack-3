package com.GodOfGames.Administrador;

import com.GodOfGames.Administrador.controllers.KafkaAdminController;
import com.GodOfGames.Administrador.controllers.RabbitAdminController;
import com.GodOfGames.Administrador.exceptions.AdminOperationException;
import com.GodOfGames.Administrador.exceptions.GlobalExceptionHandler;
import com.GodOfGames.Administrador.security.AdminRoleFilter;
import com.GodOfGames.Administrador.services.KafkaAdminService;
import com.GodOfGames.Administrador.services.RabbitAdminService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminControllersTest {

    private final KafkaAdminService kafka = mock(KafkaAdminService.class);
    private final RabbitAdminService rabbit = mock(RabbitAdminService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        AdminRoleFilter filtro = new AdminRoleFilter();
        ReflectionTestUtils.setField(filtro, "enabled", true);
        mvc = MockMvcBuilders.standaloneSetup(new KafkaAdminController(kafka), new RabbitAdminController(rabbit))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(filtro)
                .build();
    }

    @Test
    void sinIdentidadDa401() throws Exception {
        mvc.perform(get("/api/admin/kafka/topics")).andExpect(status().isUnauthorized());
    }

    @Test
    void sinRolAdminDa403() throws Exception {
        mvc.perform(get("/api/admin/kafka/topics").header("X-User-Id", "1").header("X-User-Role", "CLIENTE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminListaTopics() throws Exception {
        when(kafka.listarTopics()).thenReturn(List.of("orders.events"));
        mvc.perform(get("/api/admin/kafka/topics").header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0]").value("orders.events"));
    }

    @Test
    void creaTopicConValoresPorDefecto() throws Exception {
        mvc.perform(post("/api/admin/kafka/topics").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"demo\"}"))
                .andExpect(status().isCreated());
        verify(kafka).crearTopic("demo", 3, (short) 3, null);
    }

    @Test
    void erroresDelServicioSeTraduceAHttp() throws Exception {
        doThrow(new AdminOperationException(409, "El topic ya existe")).when(kafka).crearTopic(any(), anyInt(), anyShort(), any());
        mvc.perform(post("/api/admin/kafka/topics").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"demo\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("El topic ya existe"));
    }

    @Test
    void operacionesDeTopics() throws Exception {
        mvc.perform(put("/api/admin/kafka/topics/demo/config").header("X-User-Id", "1").header("X-User-Role", "ROLE_ADMIN")
                .contentType(MediaType.APPLICATION_JSON).content("{\"configs\":{\"retention.ms\":\"1000\"}}")).andExpect(status().isOk());
        mvc.perform(put("/api/admin/kafka/topics/demo/partitions").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                .contentType(MediaType.APPLICATION_JSON).content("{\"total\":6}")).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/kafka/topics/demo").header("X-User-Id", "1").header("X-User-Role", "ADMIN")).andExpect(status().isOk());
        mvc.perform(get("/api/admin/kafka/topics/demo").header("X-User-Id", "1").header("X-User-Role", "ADMIN")).andExpect(status().isOk());
        verify(kafka).aumentarParticiones("demo", 6);
        verify(kafka).borrarTopic("demo");
    }

    @Test
    void operacionesDeRabbit() throws Exception {
        String h1 = "X-User-Id", h2 = "X-User-Role";
        mvc.perform(post("/api/admin/rabbit/queues").header(h1, "1").header(h2, "ADMIN").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"q.demo\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/rabbit/exchanges").header(h1, "1").header(h2, "ADMIN").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"ex.demo\",\"type\":\"topic\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/admin/rabbit/bindings").header(h1, "1").header(h2, "ADMIN").contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"q.demo\",\"exchange\":\"ex.demo\",\"routingKey\":\"a.*\"}")).andExpect(status().isCreated());
        mvc.perform(delete("/api/admin/rabbit/bindings").header(h1, "1").header(h2, "ADMIN").contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"q.demo\",\"exchange\":\"ex.demo\",\"routingKey\":\"a.*\"}")).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/rabbit/queues/q.demo").header(h1, "1").header(h2, "ADMIN")).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/rabbit/exchanges/ex.demo").header(h1, "1").header(h2, "ADMIN")).andExpect(status().isOk());
        mvc.perform(get("/api/admin/rabbit/queues").header(h1, "1").header(h2, "ADMIN")).andExpect(status().isOk());
        mvc.perform(get("/api/admin/rabbit/exchanges").header(h1, "1").header(h2, "ADMIN")).andExpect(status().isOk());
        mvc.perform(get("/api/admin/rabbit/bindings").header(h1, "1").header(h2, "ADMIN")).andExpect(status().isOk());
        verify(rabbit).crearCola("q.demo", true, null, null);
        verify(rabbit).crearExchange("ex.demo", "topic", true);
        verify(rabbit).crearBinding("q.demo", null, "ex.demo", "a.*");
    }
}