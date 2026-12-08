package edu.unla.epicentro_gourmet.controllers.api.v1;

import edu.unla.epicentro_gourmet.dtos.RespuestaFestival;
import edu.unla.epicentro_gourmet.dtos.SolicitudFestival;
import edu.unla.epicentro_gourmet.dtos.PuntoEquilibrioUnidadDTO;
import edu.unla.epicentro_gourmet.services.EnumTipoUnidad;
import edu.unla.epicentro_gourmet.services.IFestivalService;
import edu.unla.epicentro_gourmet.services.implementation.ReportePuntoEquilibrioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/festivales")
@Tag(name = "Festivales", description = "Operaciones sobre festivales")
public class FestivalRestController {

    private final IFestivalService festivalService;
    private final ReportePuntoEquilibrioService reportePuntoEquilibrioService;

    public FestivalRestController(IFestivalService festivalService,
                                  ReportePuntoEquilibrioService reportePuntoEquilibrioService) {
        this.festivalService = festivalService;
        this.reportePuntoEquilibrioService = reportePuntoEquilibrioService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Crear un festival",
            description = "Registra un festival con su temporada, fechas y configuración de costos. "
                    + "La fecha de fin no puede ser anterior a la de inicio y los costos no pueden ser negativos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Festival creado",
                    content = @Content(schema = @Schema(implementation = RespuestaFestival.class))),
            @ApiResponse(responseCode = "400", description = "Datos del festival o costos inválidos",
                    content = @Content)
    })
    public ResponseEntity<RespuestaFestival> crear(@RequestBody SolicitudFestival solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(festivalService.crear(solicitud));
    }

    @GetMapping(value = "/{festivalId}/punto-equilibrio", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    @Operation(summary = "Consultar punto de equilibrio por unidad",
            description = "Devuelve los cálculos por unidad del festival. Los filtros son opcionales y se combinan. "
                    + "El porcentaje puede superar 100; una lista sin coincidencias se devuelve vacía.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultados por unidad"),
            @ApiResponse(responseCode = "302", description = "Se requiere iniciar sesión", content = @Content),
            @ApiResponse(responseCode = "400", description = "Filtro inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Se requiere un administrador autenticado", content = @Content),
            @ApiResponse(responseCode = "404", description = "Festival no encontrado", content = @Content),
            @ApiResponse(responseCode = "409", description = "No se puede calcular una unidad", content = @Content)
    })
    public List<PuntoEquilibrioUnidadDTO> puntoEquilibrio(
            @Parameter(description = "ID del festival") @PathVariable("festivalId") Long festivalId,
            @Parameter(description = "Tipo de unidad") @RequestParam(required = false) EnumTipoUnidad tipoUnidad,
            @Parameter(description = "Si la unidad alcanzó el equilibrio") @RequestParam(required = false) Boolean equilibrioAlcanzado,
            @Parameter(description = "Porcentaje cubierto mínimo, inclusive; debe ser finito y no negativo")
            @RequestParam(required = false) Double porcentajeMinimo) {
        return reportePuntoEquilibrioService.consultar(festivalId, tipoUnidad, equilibrioAlcanzado, porcentajeMinimo);
    }
}
