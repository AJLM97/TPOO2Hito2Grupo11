package edu.unla.epicentro_gourmet.dtos;

import edu.unla.epicentro_gourmet.entities.Plato;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RespuestaPlato {
    private Long id;
    private String nombre;
    private double precioVenta;
    private double costoProduccion;
    private double margen;

    public static RespuestaPlato desde(Plato plato) {
        RespuestaPlato respuesta = new RespuestaPlato();
        respuesta.setId(plato.getId());
        respuesta.setNombre(plato.getNombre());
        respuesta.setPrecioVenta(plato.getPrecioVenta());
        respuesta.setCostoProduccion(plato.getCostoProduccion());
        respuesta.setMargen(Math.round((plato.getPrecioVenta() - plato.getCostoProduccion()) * 100.0) / 100.0);
        return respuesta;
    }
}