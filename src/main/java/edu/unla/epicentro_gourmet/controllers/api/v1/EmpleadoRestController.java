package edu.unla.epicentro_gourmet.controllers.api.v1;

import edu.unla.epicentro_gourmet.dtos.RespuestaEmpleadoDTO;
import edu.unla.epicentro_gourmet.entities.UnidadVenta;
import edu.unla.epicentro_gourmet.services.IEmpleadoService;
import edu.unla.epicentro_gourmet.repositories.IUnidadVentaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/empleado")
public class EmpleadoRestController {

        private final IEmpleadoService empleadoService;
        private final IUnidadVentaRepository unidadVentaRepository;

        @Autowired
        public EmpleadoRestController(IEmpleadoService empleadoService, IUnidadVentaRepository unidadVentaRepository) {
                this.empleadoService = empleadoService;
                this.unidadVentaRepository = unidadVentaRepository;
        }

        @Operation(summary = "Buscar empleado por id", description = "Obtiene los datos detallados de un empleado específico a partir de su ID.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Empleado encontrado exitosamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "404", description = "No se encontró ningún empleado con el ID proporcionado", content = @Content)
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<RespuestaEmpleadoDTO> findEmpleadoActivoById(
                        @Parameter(description = "ID del empleado a buscar", example = "1", required = true) @PathVariable long id) {
                Optional<RespuestaEmpleadoDTO> empleadoOptional = empleadoService.findDtoEmpleadoActivoById(id);

                RespuestaEmpleadoDTO dto = empleadoOptional.orElse(null);

                if (dto == null) {
                        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
                }

                return new ResponseEntity<>(dto, HttpStatus.OK);
        }

        @Operation(summary = "Listar empleados", description = "Devuelve una lista completa de todos los empleados.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Lista de empleados obtenida correctamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class)))
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/lista",produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<List<RespuestaEmpleadoDTO>> findEmpleadosActivos() {
                List<RespuestaEmpleadoDTO> dtos = empleadoService.findAllDtoEmpleadoActivo();

                if (dtos.isEmpty()) {
                        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
                }

                return new ResponseEntity<>(dtos, HttpStatus.OK);
        }

        @Operation(summary = "Listar empleados usando filtros", description = "Devuelve una lista de empleados filtrados por unidad de venta, tipo de empleado y rango de antigüedad.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Lista de empleados obtenida correctamente", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RespuestaEmpleadoDTO.class))),
                        @ApiResponse(responseCode = "400", description = "El rango de antigüedad no es válido", content = @Content),
                        @ApiResponse(responseCode = "404", description = "No se encontró ninguna unidad de venta con el ID proporcionado", content = @Content)
        })
        @Tag(name = "Empleado")
        @GetMapping(value = "/lista-filtrada", produces = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<List<RespuestaEmpleadoDTO>> findEmpleadosActivosByUnidadVentaAndTipoEmpleadoAndAntiguedadBetween(
                        @Parameter(description = "ID de la unidad de venta", example = "1", required = true) @RequestParam long unidadVentaId,
                        @Parameter(description = "Tipo de empleado (COCINERO, CAJERO, AMBOS)", example = "COCINERO", required = false) @RequestParam String tipoEmpleado,
                        @Parameter(description = "Antigüedad mínima", example = "1", required = true) @RequestParam long antiguedadMinima,
                        @Parameter(description = "Antigüedad máxima", example = "10", required = true) @RequestParam long antiguedadMaxima) {
                if (antiguedadMinima < 0 || antiguedadMaxima < 0 || antiguedadMinima > antiguedadMaxima) {
                        return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
                }

                UnidadVenta unidadVenta = unidadVentaRepository.findById(unidadVentaId).orElse(null);

                if (unidadVenta == null) {
                        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
                }

                List<RespuestaEmpleadoDTO> dtos = empleadoService
                                .findAllDtoEmpleadoActivoByUnidadVentaAndTipoEmpleadoAndAntiguedadBetween(unidadVenta,
                                                tipoEmpleado, antiguedadMinima, antiguedadMaxima);
                return new ResponseEntity<>(dtos, HttpStatus.OK);
        }
}
