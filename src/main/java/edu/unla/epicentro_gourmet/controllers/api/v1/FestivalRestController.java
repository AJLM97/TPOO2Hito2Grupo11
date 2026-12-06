package edu.unla.epicentro_gourmet.controllers.api.v1;

import edu.unla.epicentro_gourmet.dtos.RespuestaFestival;
import edu.unla.epicentro_gourmet.dtos.SolicitudFestival;
import edu.unla.epicentro_gourmet.services.IFestivalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/festivales")
@Tag(name = "Festivales", description = "Operaciones sobre festivales")
public class FestivalRestController {

    private final IFestivalService festivalService;

    public FestivalRestController(IFestivalService festivalService) {
        this.festivalService = festivalService;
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
}
