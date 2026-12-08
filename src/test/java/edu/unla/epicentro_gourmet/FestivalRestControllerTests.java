package edu.unla.epicentro_gourmet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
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
}
