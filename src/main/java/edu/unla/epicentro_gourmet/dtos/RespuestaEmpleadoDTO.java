package edu.unla.epicentro_gourmet.dtos;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class RespuestaEmpleadoDTO {
    private long id;
    private String nombre;
    private String apellido;
    private long dni;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaIngreso;
    private String tipoEmpleado;

    public RespuestaEmpleadoDTO(long id, String nombre, String apellido, long dni, LocalDate fechaNacimiento, LocalDate fechaIngreso, String tipoEmpleado) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.dni = dni;
        this.fechaNacimiento = fechaNacimiento;
        this.fechaIngreso = fechaIngreso;
        this.tipoEmpleado = tipoEmpleado;
    }
}
