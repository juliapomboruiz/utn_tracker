package com.tuusuario.utntracker.seguridad;

import com.tuusuario.utntracker.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/** Reconoce a la persona por su sesión. Si no hay o no sirve, el pedido sigue como anónimo. */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest pedido, @NonNull HttpServletResponse respuesta,
                                    @NonNull FilterChain cadena) throws ServletException, IOException {
        token(pedido).flatMap(jwtService::leer).flatMap(this::cuentaVigente).ifPresent(cuenta ->
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(cuenta, null, cuenta.getAuthorities())));
        cadena.doFilter(pedido, respuesta);
    }

    private static Optional<String> token(HttpServletRequest pedido) {
        return vieneDeOtroSitio(pedido) ? Optional.empty() : CookieDeSesion.leer(pedido);
    }

    /**
     * El navegador agrega la cookie solo, aunque el pedido lo haya disparado otra página (CSRF).
     * Sec-Fetch-Site dice quién lo disparó, y una página no lo puede falsificar.
     */
    private static boolean vieneDeOtroSitio(HttpServletRequest pedido) {
        String origen = pedido.getHeader("Sec-Fetch-Site");
        return "cross-site".equals(origen) || "same-site".equals(origen);
    }

    private Optional<UsuarioAutenticado> cuentaVigente(JwtService.Sesion sesion) {
        return usuarioRepository.findById(sesion.usuarioId()).map(UsuarioAutenticado::new)
                .filter(cuenta -> cuenta.versionSesion() == sesion.version());
    }
}
