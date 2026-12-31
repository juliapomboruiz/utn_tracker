package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.dto.BorrarCuentaRequest;
import com.tuusuario.utntracker.dto.CambioContrasenaRequest;
import com.tuusuario.utntracker.dto.CuentaDTO;
import com.tuusuario.utntracker.seguridad.Conexion;
import com.tuusuario.utntracker.seguridad.CookieDeSesion;
import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.seguridad.UsuarioAutenticado;
import com.tuusuario.utntracker.service.CuentaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Lo que cada persona puede hacer con su propia cuenta. Nunca recibe un id: siempre es la de la sesión. */
@RestController
@RequestMapping("/api/cuenta")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaService cuentaService;
    private final JwtService jwtService;

    @GetMapping
    public CuentaDTO datos(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return new CuentaDTO(usuario.nombre(), usuario.email());
    }

    /** Cierra las demás sesiones. Quien la cambió sigue adentro, con una cookie nueva. */
    @PutMapping("/contrasena")
    public ResponseEntity<Void> cambiarContrasena(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                  @RequestBody @Valid CambioContrasenaRequest pedido,
                                                  HttpServletRequest http) {
        var actualizado = cuentaService.cambiarContrasena(usuario, Conexion.ip(http), pedido.actual(), pedido.nueva());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, CookieDeSesion.crear(jwtService.generar(actualizado)).toString()).build();
    }

    /** POST y no DELETE: lleva la contraseña en el cuerpo, y algunos intermediarios lo descartan en un DELETE. */
    @PostMapping("/borrar")
    public ResponseEntity<Void> borrar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                       @RequestBody @Valid BorrarCuentaRequest pedido, HttpServletRequest http) {
        cuentaService.borrar(usuario, Conexion.ip(http), pedido.password());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, CookieDeSesion.borrar().toString()).build();
    }
}
