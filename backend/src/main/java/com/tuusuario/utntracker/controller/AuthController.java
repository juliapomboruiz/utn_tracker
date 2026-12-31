package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.config.JwtService;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.dto.LoginRequest;
import com.tuusuario.utntracker.dto.RegistroRequest;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.Conexion;
import com.tuusuario.utntracker.seguridad.LimiteDeIntentos;
import com.tuusuario.utntracker.service.CuentaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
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
        return iniciarSesion(cuentaService.registrar(pedido));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequest pedido, HttpServletRequest http) {
        String ip = Conexion.ip(http);
        limite.antesDeEntrar(pedido.email(), ip);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(pedido.email(), pedido.password()));
        limite.entro(pedido.email(), ip);
        return iniciarSesion(usuarioRepository.findByEmail(pedido.email()).orElseThrow());
    }

    private ResponseEntity<?> iniciarSesion(Usuario usuario) {
        String token = jwtService.generateToken(new UserDetailsImpl(usuario));
        return ResponseEntity.ok(Map.of("token", token, "nombre", usuario.getNombre()));
    }
}
