package edu.unla.epicentro_gourmet.services.implementation;

import edu.unla.epicentro_gourmet.dtos.PuntoEquilibrioDTO;
import edu.unla.epicentro_gourmet.dtos.PuntoEquilibrioUnidadDTO;
import edu.unla.epicentro_gourmet.entities.FoodTruck;
import edu.unla.epicentro_gourmet.entities.PuestoDesarmable;
import edu.unla.epicentro_gourmet.entities.UnidadVenta;
import edu.unla.epicentro_gourmet.repositories.IFestivalRepository;
import edu.unla.epicentro_gourmet.repositories.IUnidadVentaRepository;
import edu.unla.epicentro_gourmet.services.EnumTipoUnidad;
import edu.unla.epicentro_gourmet.services.IPuntoEquilibrioService;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class ReportePuntoEquilibrioService {
    private final IFestivalRepository festivalRepository;
    private final IUnidadVentaRepository unidadVentaRepository;
    private final IPuntoEquilibrioService puntoEquilibrioService;

    public ReportePuntoEquilibrioService(IFestivalRepository festivalRepository,
                                        IUnidadVentaRepository unidadVentaRepository,
                                        IPuntoEquilibrioService puntoEquilibrioService) {
        this.festivalRepository = festivalRepository;
        this.unidadVentaRepository = unidadVentaRepository;
        this.puntoEquilibrioService = puntoEquilibrioService;
    }

    @Transactional(readOnly = true)
    public List<PuntoEquilibrioUnidadDTO> consultar(Long festivalId, EnumTipoUnidad tipoUnidad,
                                                     Boolean equilibrioAlcanzado, Double porcentajeMinimo) {
        if (porcentajeMinimo != null && (!Double.isFinite(porcentajeMinimo) || porcentajeMinimo < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El porcentaje mínimo debe ser un número finito mayor o igual a cero");
        }
        if (!festivalRepository.existsById(festivalId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Festival no encontrado");
        }

        LocalDate hoy = LocalDate.now();
        return unidadVentaRepository.findByFestival_Id(festivalId).stream()
                .sorted(Comparator.comparing(UnidadVenta::getCodigo, String.CASE_INSENSITIVE_ORDER))
                .map(unidad -> resultado(unidad, hoy))
                .filter(resultado -> tipoUnidad == null || resultado.tipoUnidad() == tipoUnidad)
                .filter(resultado -> equilibrioAlcanzado == null
                        || resultado.equilibrio().isEquilibrioAlcanzado() == equilibrioAlcanzado)
                .filter(resultado -> porcentajeMinimo == null
                        || resultado.equilibrio().getPorcentajeCubierto() >= porcentajeMinimo)
                .toList();
    }

    private PuntoEquilibrioUnidadDTO resultado(UnidadVenta unidad, LocalDate hoy) {
        UnidadVenta real = (UnidadVenta) Hibernate.unproxy(unidad);
        EnumTipoUnidad tipo;
        if (real instanceof FoodTruck) {
            tipo = EnumTipoUnidad.FOOD_TRUCK;
        } else if (real instanceof PuestoDesarmable) {
            tipo = EnumTipoUnidad.PUESTO_DESARMABLE;
        } else {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tipo de unidad no admitido: " + real.getCodigo());
        }
        PuntoEquilibrioDTO equilibrio = puntoEquilibrioService.calcular(real, hoy)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "No se pudo calcular el equilibrio de la unidad " + real.getCodigo()
                                + "; revise los costos del festival"));
        return new PuntoEquilibrioUnidadDTO(real.getId(), tipo, equilibrio);
    }
}
