package com.tuusuario.utntracker.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.SQLJoinTableRestriction;

@Entity
@Table(name = "materia")
@Getter @Setter @NoArgsConstructor
public class Materia {

    @Id
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false)
    private Integer anio;

    /** 0 = Anual, 1 = Primer cuatrimestre, 2 = Segundo cuatrimestre */
    @Column(nullable = false)
    private Integer cuatrimestre;

    @Column(name = "es_libre", nullable = false)
    private Boolean esLibre = false;

    @Column(name = "es_configurable", nullable = false)
    private Boolean esConfigurable = false;

    @Column(name = "es_electiva", nullable = false)
    private Boolean esElectiva = false;

    /** Solo para electivas, y solo en la base: el doble de sus horas. El resto de la app usa {@link #getHoras()}. */
    @Column(nullable = false)
    private Integer creditos = 0;

    /**
     * false = electiva que la facultad dejó de dictar. No se borra porque a quien la hizo
     * le siguen contando las horas. El default permite agregar la columna a una tabla con datos.
     */
    @Column(name = "se_dicta", nullable = false, columnDefinition = "boolean default true")
    private Boolean seDicta = true;

    // ── Correlatividades para CURSAR ───────────────────────────────────────────
    @ManyToMany
    @JoinTable(
        name = "correlatividad",
        joinColumns = @JoinColumn(name = "materia_id"),
        inverseJoinColumns = @JoinColumn(name = "correlativa_id"),
        foreignKey = @ForeignKey(name = "fk_corr_materia"),
        inverseForeignKey = @ForeignKey(name = "fk_corr_correlativa")
    )
    @Immutable // solo lectura: las correlatividades se cargan por SQL, Hibernate nunca debe reescribirlas
    @SQLJoinTableRestriction("tipo = 'CURSAR'")
    private Set<Materia> correlativasCursar = new HashSet<>();

    // ── Correlatividades para APROBAR ──────────────────────────────────────────
    @ManyToMany
    @JoinTable(
        name = "correlatividad",
        joinColumns = @JoinColumn(name = "materia_id"),
        inverseJoinColumns = @JoinColumn(name = "correlativa_id"),
        foreignKey = @ForeignKey(name = "fk_corr_materia"),
        inverseForeignKey = @ForeignKey(name = "fk_corr_correlativa")
    )
    @Immutable // solo lectura: las correlatividades se cargan por SQL, Hibernate nunca debe reescribirlas
    @SQLJoinTableRestriction("tipo = 'APROBAR'")
    private Set<Materia> correlativasAprobar = new HashSet<>();

    // ── Correlatividades para RENDIR ───────────────────────────────────────────
    @ManyToMany
    @JoinTable(
        name = "correlatividad",
        joinColumns = @JoinColumn(name = "materia_id"),
        inverseJoinColumns = @JoinColumn(name = "correlativa_id"),
        foreignKey = @ForeignKey(name = "fk_corr_materia"),
        inverseForeignKey = @ForeignKey(name = "fk_corr_correlativa")
    )
    @Immutable // solo lectura: las correlatividades se cargan por SQL, Hibernate nunca debe reescribirlas
    @SQLJoinTableRestriction("tipo = 'RENDIR'")
    private Set<Materia> correlativasRendir = new HashSet<>();

    // ELIMINADO: @OneToOne(mappedBy = "materia", fetch = FetchType.EAGER)
    // Ese campo causaba: "More than one row with the given identifier found"
    // porque materia_estado tiene UNA FILA POR USUARIO por materia.
    // El estado del usuario autenticado ahora se carga en MateriaService
    // con estadoRepository.findByUsuario(usuario) y se inyecta en MateriaDTO.from(m, estado).

    /** Horas semanales de una electiva, como las publica la facultad. */
    public int getHoras() {
        return creditos / 2;
    }
}
