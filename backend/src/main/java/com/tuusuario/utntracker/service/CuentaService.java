package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.dto.RegistroRequest;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.PoliticaDeContrasenas;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class CuentaService {

    private final UsuarioRepository usuarioRepository;
    private final MateriaEstadoRepository materiaEstadoRepository;
    private final PasswordEncoder passwordEncoder;
    private final PoliticaDeContrasenas politica;
    private final TransactionTemplate transaccion;

    /** Crea la cuenta con todas las materias en PENDIENTE: se guarda todo o nada. */
    public Usuario registrar(RegistroRequest pedido) {
        politica.validar(pedido.password(), pedido.email());
        if (usuarioRepository.findByEmail(pedido.email()).isPresent()) throw new EmailRegistradoException();

        Usuario nuevo = new Usuario();
        nuevo.setNombre(pedido.nombre());
        nuevo.setEmail(pedido.email());
        nuevo.setPassword(passwordEncoder.encode(pedido.password()));
        nuevo.setRol("USER");
        try {
            // La transacción empieza recién acá: consultar las filtraciones y calcular BCrypt tardan,
            // y no hace falta tener tomada una conexión a la base mientras tanto
            return transaccion.execute(estado -> {
                Usuario guardado = usuarioRepository.save(nuevo);
                materiaEstadoRepository.inicializarEstados(guardado.getId());
                return guardado;
            });
        } catch (DataIntegrityViolationException e) {
            throw new EmailRegistradoException(); // otro registro con el mismo email llegó a la vez
        }
    }
}
