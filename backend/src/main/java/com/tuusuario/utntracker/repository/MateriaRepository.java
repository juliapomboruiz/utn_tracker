package com.tuusuario.utntracker.repository;

import com.tuusuario.utntracker.domain.Materia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MateriaRepository extends JpaRepository<Materia, Integer> {

    long countByEsElectivaFalse();

    /**
     * Trae todas las materias con sus correlativas en un solo query.
     * El estado no viene acá: hay uno por usuario y se carga aparte en MateriaService.getAll().
     */
    @Query("""
        SELECT DISTINCT m FROM Materia m
        LEFT JOIN FETCH m.correlativasCursar
        LEFT JOIN FETCH m.correlativasAprobar
        LEFT JOIN FETCH m.correlativasRendir
        ORDER BY m.anio ASC, m.cuatrimestre ASC, m.id ASC
    """)
    List<Materia> findAllWithCorrelativas();
}