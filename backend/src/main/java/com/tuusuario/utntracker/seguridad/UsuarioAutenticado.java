package com.tuusuario.utntracker.seguridad;

import com.tuusuario.utntracker.domain.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Lo que Spring Security necesita saber de la cuenta, sin arrastrar la entidad. */
public record UsuarioAutenticado(Long id, String email, String nombre, String password, int versionSesion)
        implements UserDetails {

    public UsuarioAutenticado(Usuario u) {
        this(u.getId(), u.getEmail(), u.getNombre(), u.getPassword(), u.getVersionSesion());
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }
    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return email; }

    @Override
    public String toString() {
        return "UsuarioAutenticado[id=%d]".formatted(id);
    }
}
