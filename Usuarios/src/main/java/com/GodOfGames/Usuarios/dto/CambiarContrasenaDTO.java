package com.GodOfGames.Usuarios.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CambiarContrasenaDTO {
    private String correo;
    private String codigo;
    @Pattern(
        regexp = "^(?=.*[0-9])(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]).{8,}$",
        message = "La contrasena debe tener minimo 8 caracteres, al menos un numero y un caracter especial"
    )
    private String nuevaContrasena;
}
