package edu.unla.epicentro_gourmet.controllers.api.v1;

import edu.unla.epicentro_gourmet.dtos.FiltroPlatoDTO;
import edu.unla.epicentro_gourmet.dtos.RespuestaPlato;
import edu.unla.epicentro_gourmet.entities.UnidadVenta;
import edu.unla.epicentro_gourmet.services.IPlatoService;
import edu.unla.epicentro_gourmet.services.IUnidadVentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import edu.unla.epicentro_gourmet.dtos.SolicitudPlato;
import edu.unla.epicentro_gourmet.entities.Plato;
import edu.unla.epicentro_gourmet.services.EnumResultadoGuardadoPlato;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


import java.util.stream.Collectors;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/plato")
@Tag(name = "Platos", description = "Operaciones sobre los platos de una unidad de venta")
public class PlatoRestController {

    private final IPlatoService platoService;
    private final IUnidadVentaService unidadVentaService;

    public PlatoRestController(IPlatoService platoService, IUnidadVentaService unidadVentaService) {
        this.platoService = platoService;
        this.unidadVentaService = unidadVentaService;
    }

    @GetMapping
    @Operation(summary = "Buscar platos de una unidad de venta",
            description = "Devuelve los platos activos de la unidad, ordenados por nombre. Todos los filtros son "
                    + "opcionales y se combinan. El margen es precio de venta menos costo de producción.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Platos encontrados (la lista puede estar vacía)",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = RespuestaPlato.class)))),
            @ApiResponse(responseCode = "400", description = "Algún filtro es inválido", content = @Content),
            @ApiResponse(responseCode = "404", description = "La unidad de venta no existe", content = @Content)
    })
    public ResponseEntity<?> buscar(
            @Parameter(description = "Id de la unidad de venta", example = "1", required = true)
            @RequestParam("unidadId") Long unidadId,
            @Parameter(description = "Texto contenido en el nombre (sin distinguir mayúsculas)", example = "pizza")
            @RequestParam(value = "nombre", required = false) String nombre,
            @Parameter(description = "Precio de venta mínimo", example = "1000")
            @RequestParam(value = "precioMin", required = false) Double precioMin,
            @Parameter(description = "Precio de venta máximo", example = "5000")
            @RequestParam(value = "precioMax", required = false) Double precioMax,
            @Parameter(description = "Margen mínimo (precio de venta menos costo de producción)", example = "500")
            @RequestParam(value = "margenMin", required = false) Double margenMin) {

        String errorFiltros = validarFiltros(precioMin, precioMax);
        if (errorFiltros != null) {
            return ResponseEntity.badRequest()
                    .body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errorFiltros));
        }

        Optional<UnidadVenta> unidad = unidadVentaService.findById(unidadId);
        if (unidad.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProblemDetail.forStatusAndDetail(
                    HttpStatus.NOT_FOUND, "No existe una unidad de venta con id " + unidadId));
        }

        FiltroPlatoDTO filtro = new FiltroPlatoDTO();
        filtro.setNombre(nombre);
        filtro.setPrecioMin(precioMin);
        filtro.setPrecioMax(precioMax);
        filtro.setMargenMin(margenMin);

        List<RespuestaPlato> platos = platoService.filtrar(unidad.get(), filtro).stream()
                .map(RespuestaPlato::desde)
                .toList();
        return ResponseEntity.ok(platos);
    }

    @PostMapping
    @Operation(summary = "Crear un plato en una unidad de venta",
            description = "Crea un plato nuevo en la unidad indicada. Si existe un plato dado de baja con el mismo "
                    + "nombre, lo reactiva con los datos nuevos. No se permiten dos platos activos con el mismo "
                    + "nombre en una unidad (sin distinguir mayúsculas).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Plato creado",
                    content = @Content(schema = @Schema(implementation = RespuestaPlato.class))),
            @ApiResponse(responseCode = "200", description = "Se reactivó un plato dado de baja con ese nombre",
                    content = @Content(schema = @Schema(implementation = RespuestaPlato.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content),
            @ApiResponse(responseCode = "404", description = "La unidad de venta no existe", content = @Content),
            @ApiResponse(responseCode = "409", description = "Ya existe un plato activo con ese nombre en la unidad",
                    content = @Content)
    })
    public ResponseEntity<?> crear(@Valid @RequestBody SolicitudPlato solicitud, BindingResult result) {
        if (result.hasErrors()) {
            String detalle = result.getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .collect(Collectors.joining("; "));
            return ResponseEntity.badRequest()
                    .body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle));
        }

        Optional<UnidadVenta> unidad = unidadVentaService.findById(solicitud.getUnidadId());
        if (unidad.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProblemDetail.forStatusAndDetail(
                    HttpStatus.NOT_FOUND, "No existe una unidad de venta con id " + solicitud.getUnidadId()));
        }

        String nombre = solicitud.getNombre().trim();
        Plato candidato = new Plato(nombre, solicitud.getPrecioVenta(), solicitud.getCostoProduccion(), unidad.get());
        EnumResultadoGuardadoPlato resultado = platoService.altaOReactivar(candidato);

        if (resultado == EnumResultadoGuardadoPlato.NOMBRE_DUPLICADO) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ProblemDetail.forStatusAndDetail(
                    HttpStatus.CONFLICT, "Ya existe un plato activo con el nombre '" + nombre + "' en esta unidad"));
        }

        Optional<Plato> guardado = platoService.findByUnidadVenta(unidad.get()).stream()
                .filter(plato -> plato.getNombre().equalsIgnoreCase(nombre))
                .findFirst();
        if (guardado.isEmpty()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ProblemDetail.forStatusAndDetail(
                    HttpStatus.INTERNAL_SERVER_ERROR, "El plato se guardó pero no pudo recuperarse"));
        }

        HttpStatus estado = (resultado == EnumResultadoGuardadoPlato.CREADO) ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(estado).body(RespuestaPlato.desde(guardado.get()));
    }

    private String validarFiltros(Double precioMin, Double precioMax) {
        if ((precioMin != null && precioMin < 0) || (precioMax != null && precioMax < 0)) {
            return "Los precios no pueden ser negativos";
        }
        if (precioMin != null && precioMax != null && precioMin > precioMax) {
            return "El precio mínimo no puede ser mayor que el máximo";
        }
        return null;
    }
}