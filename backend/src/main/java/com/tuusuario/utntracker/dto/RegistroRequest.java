package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.seguridad.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Solo lo que la persona puede elegir: el rol y el id nunca vienen en el pedido. */
public record RegistroRequest(
        @NotBlank(message = "Escribí tu nombre")
        @Size(max = 60, message = "El nombre puede tener hasta 60 caracteres")
        String nombre,

        // @Email solo acepta "ana@casa": la expresión pide además un dominio con punto
        @NotBlank(message = "Escribí tu email")
        @Email(regexp = ".+@.+\\..+", message = "Ese email no es válido")
        @Size(max = 254, message = "Ese email no es válido")
        String email,

        @NotNull(message = "Escribí una contraseña")
        String password
) {
    public RegistroRequest {
        if (nombre != null) nombre = nombre.trim();
        email = Emails.normalizar(email);
    }

    /** Un record incluye todos sus campos en toString: así la contraseña no puede terminar en un log. */
    @Override
    public String toString() {
        return "RegistroRequest[oculto]";
    }
}
