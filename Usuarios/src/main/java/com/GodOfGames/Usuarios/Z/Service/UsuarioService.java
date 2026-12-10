package com.GodOfGames.Usuarios.Z.Service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import com.GodOfGames.Usuarios.Z.config.RabbitMQConfig;
import com.GodOfGames.Usuarios.Z.messaging.RecuperacionEvent;
import com.GodOfGames.Usuarios.Z.models.Rol;
import com.GodOfGames.Usuarios.Z.models.Usuario;
import com.GodOfGames.Usuarios.Z.repositories.UsuarioRepository;
import com.GodOfGames.Usuarios.dto.ActualizarPerfilDTO;
import com.GodOfGames.Usuarios.dto.CambiarContrasenaDTO;
import com.GodOfGames.Usuarios.dto.CambiarContrasenasincodigoDTO;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final RabbitTemplate rabbitTemplate;
    private final WebClient webClient;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                          RabbitTemplate rabbitTemplate, WebClient.Builder webClientBuilder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.rabbitTemplate = rabbitTemplate;
        this.webClient = webClientBuilder.baseUrl("http://notificaciones-service:8088").build();
    }

    public Usuario registrarUsuario(Usuario nuevoUsuario) {
        log.info("Iniciando registro para: {}", nuevoUsuario.getCorreo());
        if (usuarioRepository.findByCorreo(nuevoUsuario.getCorreo()).isPresent()) {
            throw new RuntimeException("Error: El correo ya esta registrado en GodOfGames.");
        }
        String correoNormalizado = nuevoUsuario.getCorreo().trim().toLowerCase();
        if (correoNormalizado.equals("diego@godofgames.com")) {
            nuevoUsuario.setRol(Rol.ADMIN);
        } else {
            if (nuevoUsuario.getRol() == Rol.ADMIN) nuevoUsuario.setRol(Rol.CLIENTE);
            if (nuevoUsuario.getRol() == null) nuevoUsuario.setRol(Rol.CLIENTE);
        }
        nuevoUsuario.setContrasena(passwordEncoder.encode(nuevoUsuario.getContrasena()));
        nuevoUsuario.setActivo(true);
        Usuario usuarioGuardado = usuarioRepository.save(nuevoUsuario);
        log.info("Usuario registrado con ID: {} y Rol: {}", usuarioGuardado.getId(), usuarioGuardado.getRol());
        return usuarioGuardado;
    }

    public Usuario iniciarSesion(String correo, String contrasenaPlana) {
        log.info("Inicio de sesion para: {}", correo);
        Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreo(correo);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            if (!usuario.isActivo()) throw new RuntimeException("Cuenta desactivada. Contacta al administrador.");
            if (passwordEncoder.matches(contrasenaPlana, usuario.getContrasena())) {
                log.info("Autenticacion exitosa para: {}", correo);
                return usuario;
            }
        }
        throw new RuntimeException("Credenciales invalidas.");
    }

    public Usuario actualizarUsuario(Long id, ActualizarPerfilDTO datosActualizados) {
    return usuarioRepository.findById(id).map(usuarioExistente -> {
        usuarioExistente.setNombre(datosActualizados.getNombre());

        // Verificar que el nuevo correo no esté en uso por otro usuario
        String nuevoCorreo = datosActualizados.getCorreo().trim().toLowerCase();
        if (!nuevoCorreo.equals(usuarioExistente.getCorreo())) {
            if (usuarioRepository.findByCorreo(nuevoCorreo).isPresent()) {
                throw new RuntimeException("Error: El correo ya está registrado por otro usuario.");
            }
            usuarioExistente.setCorreo(nuevoCorreo);
        }

        return usuarioRepository.save(usuarioExistente);
    }).orElseThrow(() -> new RuntimeException("Error: Usuario no encontrado."));
}


    public Usuario toggleActivarUsuario(Long id) {
        return usuarioRepository.findById(id).map(usuario -> {
            usuario.setActivo(!usuario.isActivo());
            log.info("Usuario ID {} -> activo: {}", id, usuario.isActivo());
            return usuarioRepository.save(usuario);
        }).orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    public void solicitarRecuperacion(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("No existe una cuenta con ese correo."));
        RecuperacionEvent event = new RecuperacionEvent(usuario.getCorreo(), usuario.getNombre());
        // Comando asincrono: exchange cmd.direct con routing key email.send (cola q.cmd.email)
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_DIRECT, RabbitMQConfig.RK_EMAIL, event);
        log.info("Evento de recuperacion enviado para: {}", correo);
    }

    public void cambiarContrasenaConCodigo(CambiarContrasenaDTO dto) {
        Map respuesta = webClient.post()
                .uri("/api/notificaciones/verificar-codigo?correo={c}&codigo={k}",
                        dto.getCorreo(), dto.getCodigo())
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        if (respuesta == null || !(Boolean) respuesta.get("valido")) {
            throw new RuntimeException("Codigo invalido o expirado.");
        }

        Usuario usuario = usuarioRepository.findByCorreo(dto.getCorreo())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
        usuario.setContrasena(passwordEncoder.encode(dto.getNuevaContrasena()));
        usuarioRepository.save(usuario);
        log.info("Contrasena cambiada exitosamente para: {}", dto.getCorreo());
    }


    public void cambiarContrasena(CambiarContrasenasincodigoDTO dto) {
    Usuario usuario = usuarioRepository.findByCorreo(dto.getCorreo())
            .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));

    if (!passwordEncoder.matches(dto.getContrasenaActual(), usuario.getContrasena())) {
        throw new RuntimeException("La contraseña actual es incorrecta.");
    }

    if (passwordEncoder.matches(dto.getNuevaContrasena(), usuario.getContrasena())) {
        throw new RuntimeException("La nueva contraseña no puede ser igual a la actual.");
    }

    usuario.setContrasena(passwordEncoder.encode(dto.getNuevaContrasena()));
    usuarioRepository.save(usuario);
    log.info("Contrasena cambiada exitosamente para: {}", dto.getCorreo());
}


    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll();
    }

    public Usuario CrearUsuarioAdmin(Usuario nuevoAdmin) {
        log.info("Iniciando registro para: {}", nuevoAdmin.getCorreo());
        if (usuarioRepository.findByCorreo(nuevoAdmin.getCorreo()).isPresent()) {
            throw new RuntimeException("Error: El correo ya esta registrado en GodOfGames.");
        }

        nuevoAdmin.setRol(Rol.ADMIN);
        nuevoAdmin.setContrasena(passwordEncoder.encode(nuevoAdmin.getContrasena()));
        nuevoAdmin.setActivo(true);
        Usuario usuarioGuardado = usuarioRepository.save(nuevoAdmin);
        log.info("Admin registrado con ID: {}", usuarioGuardado.getId());
        return usuarioGuardado;
    }

}