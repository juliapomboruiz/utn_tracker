package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.domain.enums.Estado;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class UpdateEstadoRequest {

    @NotNull(message = "El estado es obligatorio")
    private Estado estado;

    @DecimalMin(value = "1.00", message = "La nota mínima es 1")
    @DecimalMax(value = "10.00", message = "La nota máxima es 10")
    private BigDecimal nota;

    @Min(value = 1950, message = "Ese año no es válido")
    @Max(value = 2100, message = "Ese año no es válido")
    private Integer anioAcademico;

    @Min(value = 0, message = "Ese cuatrimestre no es válido") // 0 = anual
    @Max(value = 2, message = "Ese cuatrimestre no es válido")
    private Integer cuatrimestreCursado;

    /** El alumno confirma que cursa/aprobó la materia por excepción a las correlatividades. */
    private Boolean excepcion;
}
