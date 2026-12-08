package edu.unla.epicentro_gourmet;

import edu.unla.epicentro_gourmet.entities.Costos;
import edu.unla.epicentro_gourmet.entities.EnumTemporadaFestival;
import edu.unla.epicentro_gourmet.entities.Festival;
import edu.unla.epicentro_gourmet.entities.FoodTruck;
import edu.unla.epicentro_gourmet.entities.ItemPedido;
import edu.unla.epicentro_gourmet.entities.Pedido;
import edu.unla.epicentro_gourmet.entities.Plato;
import edu.unla.epicentro_gourmet.entities.PuestoDesarmable;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FestivalRestControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private static final String FESTIVAL_VALIDO = """
            {
              "nombre": "Festival de Verano",
              "temporada": "VERANO",
              "fechaInicio": "2027-01-10",
              "fechaFin": "2027-01-12",
              "costos": {
                "costoSuperficie": 500,
                "costoMontaje": 10,
                "plusElectricidad": 2000,
                "plusLavaplatos": 50000,
                "plusAyudante": 100000,
                "plusCocinero": 150000,
                "plusAntiguedad": 5000,
                "sueldoBase": 100000,
                "aplicacionCostoSuperficie": "TODAS",
                "aplicacionCostoMontaje": "PUESTO_DESARMABLE",
                "aplicacionPlusElectricidad": "FOOD_TRUCK"
              }
            }
            """;

    @Test
    void creaFestivalYLoConservaEnLaConsultaExistente() throws Exception {
        mockMvc.perform(post("/api/v1/festivales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FESTIVAL_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Festival de Verano"))
                .andExpect(jsonPath("$.costos.costoSuperficie").value(500));

        mockMvc.perform(get("/api/v1/festivales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Festival de Verano"));
    }

    @Test
    void rechazaPeriodoInvertidoYCostosNegativos() throws Exception {
        mockMvc.perform(post("/api/v1/festivales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FESTIVAL_VALIDO.replace("2027-01-12", "2027-01-09")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/festivales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(FESTIVAL_VALIDO.replace("\"costoSuperficie\": 500", "\"costoSuperficie\": -1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void documentaPostEnOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"/api/v1/festivales\"")))
                .andExpect(content().string(containsString("Crear un festival")));
    }

    @Test
    void calculaYFiltraElEquilibrioPorUnidadSinMezclarFestivales() throws Exception {
        Festival festival = crearFestivalConUnidades();
        Festival otro = crearFestival("Otro festival", true);
        entityManager.persist(new FoodTruck("Otro", "OTRO", 1, otro, "XYZ", false, null));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(reporte(festival.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].unidadId").isNumber())
                .andExpect(jsonPath("$[0].tipoUnidad").value("FOOD_TRUCK"))
                .andExpect(jsonPath("$[0].equilibrio.codigoUnidad").value("FT01"))
                .andExpect(jsonPath("$[0].equilibrio.ventas").value(250))
                .andExpect(jsonPath("$[0].equilibrio.costoPlatos").value(50))
                .andExpect(jsonPath("$[0].equilibrio.porcentajeCubierto").value(200))
                .andExpect(jsonPath("$[0].equilibrio.equilibrioAlcanzado").value(true))
                .andExpect(jsonPath("$[1].equilibrio.codigoUnidad").value("PD01"))
                .andExpect(jsonPath("$[1].equilibrio.porcentajeCubierto").value(0))
                .andExpect(jsonPath("$[1].equilibrio.equilibrioAlcanzado").value(false))
                .andExpect(jsonPath("$[1].equilibrio.ventasNecesarias").doesNotExist());

        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(reporte(festival.getId()).param("tipoUnidad", "PUESTO_DESARMABLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].equilibrio.codigoUnidad").value("PD01"));
        mockMvc.perform(reporte(festival.getId()).param("equilibrioAlcanzado", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].equilibrio.codigoUnidad").value("FT01"));
        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].equilibrio.codigoUnidad").value("FT01"));
        mockMvc.perform(reporte(festival.getId()).param("tipoUnidad", "FOOD_TRUCK")
                        .param("equilibrioAlcanzado", "true").param("porcentajeMinimo", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(reporte(festival.getId()).param("tipoUnidad", "PUESTO_DESARMABLE")
                        .param("equilibrioAlcanzado", "false").param("porcentajeMinimo", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(reporte(festival.getId()).param("tipoUnidad", "FOOD_TRUCK")
                        .param("equilibrioAlcanzado", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "200.01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void validaFiltrosYFestivalYDevuelveListaVaciaSinUnidades() throws Exception {
        Festival festival = crearFestival("Sin unidades", true);
        entityManager.flush();
        mockMvc.perform(reporte(festival.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(reporte(999999L)).andExpect(status().isNotFound());
        mockMvc.perform(reporte(festival.getId()).param("tipoUnidad", "DESCONOCIDO"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(reporte(festival.getId()).param("equilibrioAlcanzado", "quizas"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "NaN"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(reporte(festival.getId()).param("porcentajeMinimo", "0"))
                .andExpect(status().isOk());
    }

    @Test
    void exigeAdministradorYDocumentaElGet() throws Exception {
        mockMvc.perform(get("/api/v1/festivales/1/punto-equilibrio"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/api/v1/festivales/1/punto-equilibrio")
                        .with(user("responsable").authorities(new SimpleGrantedAuthority("RESPONSABLE"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/festivales/{festivalId}/punto-equilibrio")))
                .andExpect(jsonPath("$.paths['/api/v1/festivales/{festivalId}/punto-equilibrio'].get.parameters[?(@.name == 'tipoUnidad')]").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/festivales/{festivalId}/punto-equilibrio'].get.parameters[?(@.name == 'equilibrioAlcanzado')]").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/festivales/{festivalId}/punto-equilibrio'].get.parameters[?(@.name == 'porcentajeMinimo')]").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/festivales/{festivalId}/punto-equilibrio'].get.responses['409']").exists());
    }

    @Test
    void noDevuelveReporteParcialSiFaltanCostos() throws Exception {
        Festival festival = crearFestival("Sin costos", false);
        entityManager.persist(new FoodTruck("Unidad", "FT01", 1, festival, "ABC", false, null));
        entityManager.flush();
        mockMvc.perform(reporte(festival.getId())).andExpect(status().isConflict());
    }

    private MockHttpServletRequestBuilder reporte(Long festivalId) {
        return get("/api/v1/festivales/{festivalId}/punto-equilibrio", festivalId)
                .with(user("admin").authorities(new SimpleGrantedAuthority("ADMINISTRADOR")));
    }

    private Festival crearFestival(String nombre, boolean conCostos) {
        Costos costos = conCostos ? new Costos(100, 0, 0, 0, 0, 0, 0, 0) : null;
        Festival festival = new Festival(nombre, EnumTemporadaFestival.VERANO,
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 12), costos);
        entityManager.persist(festival);
        return festival;
    }

    private Festival crearFestivalConUnidades() {
        Festival festival = crearFestival("Festival", true);
        FoodTruck foodTruck = new FoodTruck("Food truck", "FT01", 1, festival, "ABC", false, null);
        PuestoDesarmable puesto = new PuestoDesarmable("Puesto", "PD01", 1, festival, 1, 0, null);
        entityManager.persist(foodTruck);
        entityManager.persist(puesto);
        Plato plato = new Plato("Plato", 250, 50, foodTruck);
        entityManager.persist(plato);
        Pedido cerrado = new Pedido(LocalDateTime.of(2027, 1, 10, 12, 0), foodTruck);
        cerrado.setFestival(festival);
        cerrado.setCerrado(true);
        cerrado.getItems().add(new ItemPedido(plato, cerrado, 1));
        entityManager.persist(cerrado);
        Pedido abierto = new Pedido(LocalDateTime.of(2027, 1, 10, 13, 0), foodTruck);
        abierto.setFestival(festival);
        abierto.getItems().add(new ItemPedido(plato, abierto, 1));
        entityManager.persist(abierto);
        return festival;
    }
}
