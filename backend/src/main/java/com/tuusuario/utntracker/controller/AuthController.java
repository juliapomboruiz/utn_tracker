package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.dto.LoginRequest;
import com.tuusuario.utntracker.dto.RegistroRequest;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.Conexion;
import com.tuusuario.utntracker.seguridad.CookieDeSesion;
import com.tuusuario.utntracker.seguridad.LimiteDeIntentos;
import com.tuusuario.utntracker.seguridad.UsuarioAutenticado;
import com.tuusuario.utntracker.service.CuentaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final CuentaService cuentaService;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final LimiteDeIntentos limite;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegistroRequest pedido, HttpServletRequest http) {
        limite.antesDeRegistrar(Conexion.ip(http));
        return iniciarSesion(new UsuarioAutenticado(cuentaService.registrar(pedido)));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequest pedido, HttpServletRequest http) {
        String ip = Conexion.ip(http);
        limite.antesDeEntrar(pedido.email(), ip);
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(pedido.email(), pedido.password()));
        limite.entro(pedido.email(), ip);
        return iniciarSesion((UsuarioAutenticado) auth.getPrincipal());
    }

    /**
     * Borra la cookie y además anula la sesión en el servidor, en todos los dispositivos: si alguien
     * hubiera copiado el token, tampoco le sirve. Sin sesión también responde bien, para poder limpiar
     * una cookie vencida.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        if (usuario != null) usuarioRepository.cerrarSesiones(usuario.id());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, CookieDeSesion.borrar().toString()).build();
    }

    /** El token va en la cookie. También en el cuerpo, mientras el frontend publicado lo siga usando. */
    private ResponseEntity<?> iniciarSesion(UsuarioAutenticado usuario) {
        String token = jwtService.generar(usuario);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, CookieDeSesion.crear(token).toString())
                .body(Map.of("token", token, "nombre", usuario.nombre()));
    }
}
