package edu.unla.epicentro_gourmet.controllers.api.v1;

import edu.unla.epicentro_gourmet.dtos.SolicitudEmpleadoDTO;
import edu.unla.epicentro_gourmet.dtos.InformacionEmpleadoDTO;
import edu.unla.epicentro_gourmet.dtos.RespuestaEmpleadoDTO;
import edu.unla.epicentro_gourmet.entities.Cajero;
import edu.unla.epicentro_gourmet.entities.Cocinero;
import edu.unla.epicentro_gourmet.entities.Empleado;
import edu.unla.epicentro_gourmet.entities.Festival;
import edu.unla.epicentro_gourmet.entities.UnidadVenta;
import edu.unla.epicentro_gourmet.services.EnumResultadoAltaEmpleado;
import edu.unla.epicentro_gourmet.services.IEmpleadoService;
import edu.unla.epicentro_gourmet.services.IUnidadVentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.BindingResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/empleado")
public class EmpleadoRestController {

        private final IEmpleadoService empleadoService;
        private final IUnidadVentaService unidadVentaService;

        @Autowired
        public EmpleadoRestController(IEmpleadoService empleadoService,
                        IUnidadVentaService unidadVentaService) {
                this.empleadoService = empleadoService;
                this.unidadVentaService = unidadVentaService;
        }

        @Operation(summary = "Buscar empleado por id", description = "Obtiene los datos detallados de un empleado específico a partir de su ID.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Empleado encontrado exitosamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "404", description = "No se encontró ningún empleado con el ID proporcionado", content = @Content)
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<?> findEmpleadoActivoById(
                        @Parameter(description = "ID del empleado a buscar", example = "1", required = true) @PathVariable long id) {
                Optional<RespuestaEmpleadoDTO> empleadoOptional = empleadoService.findDtoEmpleadoActivoById(id);

                if (empleadoOptional.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body("No se encontró ningún empleado activo con el ID proporcionado");
                }

                return ResponseEntity.status(HttpStatus.OK).body(empleadoOptional.get());
        }

        @Operation(summary = "Listar empleados", description = "Devuelve una lista completa de todos los empleados.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Lista de empleados obtenida correctamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class)))
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/lista", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<?> findEmpleadosActivos() {
                List<RespuestaEmpleadoDTO> dtos = empleadoService.findAllDtoEmpleadoActivo();

                if (dtos.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body("No se encontró ningún empleado activo");
                }

                return ResponseEntity.status(HttpStatus.OK).body(dtos);
        }

        @Operation(summary = "Listar empleados usando filtros", description = "Devuelve una lista de empleados filtrados por unidad de venta, tipo de empleado y rango de antigüedad.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Lista de empleados obtenida correctamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "400", description = "El rango de antigüedad no es válido", content = @Content),
                        @ApiResponse(responseCode = "404", description = "No se encontró ninguna unidad de venta con el ID proporcionado", content = @Content)
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/lista-filtrada", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<?> findEmpleadosActivosByUnidadVentaAndTipoEmpleadoAndAntiguedadBetween(
                        @Parameter(description = "ID de la unidad de venta", example = "1", required = true) @RequestParam long unidadVentaId,
                        @Parameter(description = "Tipo de empleado (COCINERO, CAJERO, AMBOS)", example = "COCINERO", required = false) @RequestParam String tipoEmpleado,
                        @Parameter(description = "Antigüedad mínima", example = "1", required = true) @RequestParam long antiguedadMinima,
                        @Parameter(description = "Antigüedad máxima", example = "10", required = true) @RequestParam long antiguedadMaxima) {
                if (antiguedadMinima < 0 || antiguedadMaxima < 0 || antiguedadMinima > antiguedadMaxima) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body("El rango de antigüedad no es válido");
                }

                Optional<UnidadVenta> unidadVentaOptional = unidadVentaService.findById(unidadVentaId);

                if (!unidadVentaOptional.isPresent()) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body("No se encontró ninguna unidad de venta con el ID proporcionado");
                }

                List<RespuestaEmpleadoDTO> dtos = empleadoService
                                .findAllDtoEmpleadoActivoByUnidadVentaAndTipoEmpleadoAndAntiguedadBetween(
                                                unidadVentaOptional.get(),
                                                tipoEmpleado, antiguedadMinima, antiguedadMaxima);

                return ResponseEntity.status(HttpStatus.OK).body(dtos);
        }

        @PreAuthorize("hasAuthority('RESPONSABLE')")
        @Operation(summary = "Crear o reactivar un empleado", description = "Crea o reactiva un empleado en la unidad de venta del responsable y le envía al empleado un correo con sus credenciales.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "201", description = "Empleado creado", content = @Content(schema = @Schema(implementation = InformacionEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "200", description = "Empleado previamente dado de baja reactivado", content = @Content(schema = @Schema(implementation = InformacionEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Se requiere un responsable autenticado", content = @Content),
                        @ApiResponse(responseCode = "404", description = "El responsable no tiene una unidad de venta", content = @Content),
                        @ApiResponse(responseCode = "409", description = "El DNI ya le pertenece a un empleado activo / El DNI ya le pertenece a un empleado dado de baja, que al ser de un tipo de empleado diferente, impide su reactivación", content = @Content),
                        @ApiResponse(responseCode = "500", description = "Error al traer los datos del empleado recién creado o reactivado", content = @Content),
                        @ApiResponse(responseCode = "409", description = "No se puede crear un empleado si el festival ha concluido", content = @Content),
                        @ApiResponse(responseCode = "400", description = "El empleado debe tener al menos 18 años", content = @Content),
        })
        @Tag(name = "Empleado")
        @PostMapping(value = "/crear", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<?> createEmpleado(@Valid @RequestBody SolicitudEmpleadoDTO solicitud, BindingResult result,
                        Authentication authentication) {
                if (result.hasErrors()) {
                        return ResponseEntity.badRequest()
                                        .body(ProblemDetail.forStatusAndDetail(
                                                        HttpStatus.BAD_REQUEST,
                                                        "Alguno de los datos del empleado no son válidos"));
                }

                if (solicitud.getFechaNacimiento() != null) {
                        LocalDate fechaMinima = LocalDate.now().minusYears(18);
                        if (solicitud.getFechaNacimiento().isAfter(fechaMinima)) {
                                return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(
                                                HttpStatus.BAD_REQUEST,
                                                "El empleado debe tener al menos 18 años"));
                        }
                }

                String tipoEmpleado = solicitud.getTipoEmpleado().trim().toUpperCase(Locale.ROOT);
                if ((tipoEmpleado.equals("CAJERO") && solicitud.getTurnoTrabajo() == null)
                                || (tipoEmpleado.equals("COCINERO") && solicitud.getCategoriaCocinero() == null)) {
                        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(
                                        HttpStatus.BAD_REQUEST,
                                        "Debe indicar el turno para un cajero o la categoría para un cocinero"));
                }

                Optional<UnidadVenta> unidadVentaOptional = unidadVentaService
                                .getUnidadVentaFromResponsableEmail(authentication.getName());
                if (unidadVentaOptional.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProblemDetail.forStatusAndDetail(
                                        HttpStatus.NOT_FOUND,
                                        "El responsable autenticado no tiene una unidad de venta asignada"));
                }

                Festival festival = unidadVentaOptional.get().getFestival();
                if (festival != null && festival.getFechaFin().isBefore(LocalDate.now())) {
                        return ResponseEntity.status(HttpStatus.CONFLICT).body(ProblemDetail.forStatusAndDetail(
                                        HttpStatus.CONFLICT,
                                        "No se puede crear o reactivar un empleado si el festival ha concluido"));
                }

                Empleado posibleNuevoEmpleado;
                if (tipoEmpleado.equals("CAJERO")) {
                        posibleNuevoEmpleado = new Cajero(solicitud.getNombre().trim(), solicitud.getApellido().trim(),
                                        solicitud.getDni(), solicitud.getFechaNacimiento(),
                                        LocalDate.now(), unidadVentaOptional.get(), solicitud.getTurnoTrabajo(), null);
                } else {
                        posibleNuevoEmpleado = new Cocinero(solicitud.getNombre().trim(),
                                        solicitud.getApellido().trim(),
                                        solicitud.getDni(), solicitud.getFechaNacimiento(),
                                        LocalDate.now(), unidadVentaOptional.get(), solicitud.getCategoriaCocinero(),
                                        null);
                }

                EnumResultadoAltaEmpleado resultado = empleadoService.altaOReactivar(posibleNuevoEmpleado,
                                solicitud.getEmailPersonal().trim());
                if (resultado == EnumResultadoAltaEmpleado.DNI_YA_ACTIVO
                                || resultado == EnumResultadoAltaEmpleado.TIPO_DISTINTO) {
                        return ResponseEntity.status(HttpStatus.CONFLICT).body(ProblemDetail.forStatusAndDetail(
                                        HttpStatus.CONFLICT,
                                        resultado == EnumResultadoAltaEmpleado.DNI_YA_ACTIVO
                                                        ? "Ya existe un empleado activo con ese DNI"
                                                        : "El DNI pertenece a un empleado dado de baja que es de un tipo diferente, impidiendo su reactivación"));
                }

                Optional<InformacionEmpleadoDTO> empleadoDtoOptional = empleadoService
                                .obtenerInformacion(solicitud.getDni().toString() + "@epicentro.com");

                if (empleadoDtoOptional.isEmpty()) {
                        return ResponseEntity.internalServerError().body(ProblemDetail.forStatusAndDetail(
                                        HttpStatus.INTERNAL_SERVER_ERROR,
                                        "Hubo un error al traer los datos del empleado recién creado o reactivado"));
                }

                return ResponseEntity.status(HttpStatus.OK).body(empleadoDtoOptional.get());
        }
}
