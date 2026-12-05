package edu.unla.epicentro_gourmet.dtos;

import edu.unla.epicentro_gourmet.entities.EnumCategoriaCocinero;
import edu.unla.epicentro_gourmet.entities.EnumTurnoCajero;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class SolicitudEmpleado {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 25, message = "El nombre debe tener entre 3 y 25 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(min = 3, max = 25, message = "El apellido debe tener entre 3 y 25 caracteres")
    private String apellido;

    @NotNull(message = "El DNI es obligatorio")
    @Min(value = 1_000_000, message = "El DNI debe tener al menos 7 cifras")
    @Max(value = 99_999_999, message = "El DNI no puede tener más de 8 cifras")
    private Long dni;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El email personal es obligatorio")
    @Email(message = "El email personal no tiene un formato válido")
    private String emailPersonal;

    @NotBlank(message = "El tipo de empleado es obligatorio")
    @Pattern(regexp = "(?i)^(CAJERO|COCINERO)$", message = "El tipo de empleado debe ser CAJERO o COCINERO")
    @Schema(description = "Rol del empleado", allowableValues = {"CAJERO", "COCINERO"})
    private String tipoEmpleado;

    @Schema(description = "Obligatorio si es un empleado de tipo CAJERO")
    private EnumTurnoCajero turnoTrabajo;

    @Schema(description = "Obligatoria si es un empleado de tipo COCINERO")
    private EnumCategoriaCocinero categoriaCocinero;
}
