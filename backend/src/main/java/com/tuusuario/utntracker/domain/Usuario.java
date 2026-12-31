package com.tuusuario.utntracker.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario")
@Getter @Setter @NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String nombre;

    private String rol;

    /** Al sumarle uno se cierran todas las sesiones abiertas de la cuenta (ver JwtService). */
    @Column(name = "version_sesion", nullable = false)
    private int versionSesion;
}