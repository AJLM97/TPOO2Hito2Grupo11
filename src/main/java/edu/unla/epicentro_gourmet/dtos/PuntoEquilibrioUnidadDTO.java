package edu.unla.epicentro_gourmet.dtos;

import edu.unla.epicentro_gourmet.services.EnumTipoUnidad;

public record PuntoEquilibrioUnidadDTO(Long unidadId, EnumTipoUnidad tipoUnidad, PuntoEquilibrioDTO equilibrio) {
}
