package com.tuusuario.utntracker.repository;

import com.tuusuario.utntracker.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    // Este método mágico permite a Spring buscar usuarios por su email automáticamente
    Optional<Usuario> findByEmail(String email);

    @Modifying
    @Transactional
    @Query("UPDATE Usuario u SET u.versionSesion = u.versionSesion + 1 WHERE u.id = :id")
    void cerrarSesiones(Long id);

    /** La contraseña y la versión cambian juntas: no hay un momento en que la nueva conviva con sesiones viejas. */
    @Modifying
    @Transactional
    @Query("UPDATE Usuario u SET u.password = :password, u.versionSesion = u.versionSesion + 1 WHERE u.id = :id")
    void cambiarContrasena(Long id, String password);
}
