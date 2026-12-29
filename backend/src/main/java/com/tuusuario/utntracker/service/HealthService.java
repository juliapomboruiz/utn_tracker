package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.repository.MateriaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthService {

    private final MateriaRepository materiaRepository;

    /**
     * Hace una consulta real a una tabla: así comprobamos que la base responde
     * y, de paso, generamos la actividad que evita que Supabase pause el proyecto.
     */
    public boolean baseDeDatosDisponible() {
        try {
            materiaRepository.count();
            return true;
        } catch (DataAccessException | TransactionException e) {
            // Sin conexión, Spring falla al abrir la transacción (TransactionException);
            // si la conexión existe pero falla la consulta, lanza DataAccessException.
            log.warn("La base de datos no responde: {}", e.getMessage());
            return false;
        }
    }
}
