package mx.edu.itch.eventoitch.qr.controller;

import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import mx.edu.itch.eventoitch.qr.client.AgendaRemota;
import mx.edu.itch.eventoitch.qr.client.AgendasClient;
import mx.edu.itch.eventoitch.qr.client.InscripcionRemota;
import mx.edu.itch.eventoitch.qr.client.InscripcionesClient;
import mx.edu.itch.eventoitch.qr.repository.CodigoQrRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API con la cadena de seguridad real y H2; ms-inscripciones y ms-agenda se simulan.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CodigoQrControllerTest {

    private static final String SECRETO = "secreto-de-pruebas-con-al-menos-treinta-y-dos-caracteres";
    private static final String URL = "/api/v1/codigos-qr";
    private static final long ESTUDIANTE = 7;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CodigoQrRepository repository;
    @MockitoBean
    private InscripcionesClient inscripcionesClient;
    @MockitoBean
    private AgendasClient agendasClient;

    @AfterEach
    void limpiar() {
        repository.deleteAll();
    }

    @Test
    void estudianteGeneraYOrganizadorValidaUnaSolaVez() throws Exception {
        inscripcion("INSCRITO");
        String respuesta = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inscripcionId\":5}").header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString(URL + "/")))
                .andExpect(jsonPath("$.estudianteId").value(ESTUDIANTE))
                .andExpect(jsonPath("$.agendaId").value(20))
                .andExpect(jsonPath("$.fueUsado").value(false))
                .andReturn().getResponse().getContentAsString();
        String codigo = JsonPath.read(respuesta, "$.codigo");
        Integer id = JsonPath.read(respuesta, "$.id");

        String validacion = "{\"codigo\":\"" + codigo + "\"}";
        mvc.perform(post(URL + "/validaciones").contentType(MediaType.APPLICATION_JSON).content(validacion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(1, "ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscripcionId").value(5));
        mvc.perform(post(URL + "/validaciones").contentType(MediaType.APPLICATION_JSON).content(validacion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(1, "ORGANIZADOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El código QR ya fue utilizado"));

        mvc.perform(get(URL + "/" + id).header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fueUsado").value(true))
                .andExpect(jsonPath("$.codigo").doesNotExist());
        mvc.perform(get(URL + "/" + id + "/imagen").header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void organizadorConsultaElCodigoSinGastarloYElEstudianteNoPuede() throws Exception {
        inscripcion("INSCRITO");
        String cuerpo = "{\"codigo\":\"" + JsonPath.read(generar(), "$.codigo") + "\"}";

        mvc.perform(post(URL + "/consultas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/consultas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header(HttpHeaders.AUTHORIZATION, bearer(1, "ORGANIZADOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscripcionId").value(5))
                .andExpect(jsonPath("$.estudianteId").value(ESTUDIANTE))
                .andExpect(jsonPath("$.fechaUso").doesNotExist());
        mvc.perform(post(URL + "/validaciones").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header(HttpHeaders.AUTHORIZATION, bearer(1, "ORGANIZADOR")))
                .andExpect(status().isOk());
    }

    @Test
    void regenerarInvalidaElCodigoAnterior() throws Exception {
        inscripcion("INSCRITO");
        String anterior = JsonPath.read(generar(), "$.codigo");
        generar();

        mvc.perform(post(URL + "/validaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + anterior + "\"}").header(HttpHeaders.AUTHORIZATION, bearer(1, "ADMINISTRADOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void otroEstudianteNoPuedeVerNiGenerarElCodigo() throws Exception {
        inscripcion("INSCRITO");
        Integer id = JsonPath.read(generar(), "$.id");

        mvc.perform(get(URL + "/" + id).header(HttpHeaders.AUTHORIZATION, bearer(99, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":5}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(99, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void inscripcionCanceladaResponde409() throws Exception {
        inscripcion("CANCELADO");
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":5}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isConflict());
    }

    @Test
    void eventoSinAgendaNoGeneraCodigo() throws Exception {
        when(inscripcionesClient.buscar(5L)).thenReturn(Optional.of(new InscripcionRemota(5L, 10L, ESTUDIANTE, "INSCRITO")));
        when(agendasClient.buscarPorEvento(10L)).thenReturn(List.of());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":5}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El evento no tiene una agenda vigente; no se puede generar el código QR"));
    }

    @Test
    void inscripcionInexistenteResponde404() throws Exception {
        when(inscripcionesClient.buscar(5L)).thenReturn(Optional.empty());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":5}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void estudianteNoPuedeValidarNiEliminar() throws Exception {
        mvc.perform(post(URL + "/validaciones").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":\"x\"}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/1").header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorDaDeBajaElCodigo() throws Exception {
        inscripcion("INSCRITO");
        Integer id = JsonPath.read(generar(), "$.id");

        mvc.perform(delete(URL + "/" + id).header(HttpHeaders.AUTHORIZATION, bearer(1, "ADMINISTRADOR")))
                .andExpect(status().isNoContent());
        mvc.perform(get(URL + "/inscripciones/5").header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get(URL + "/1")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void validaCamposObligatorios() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0].campo").value("inscripcionId"));
    }

    /** Inscripción al evento 10, que tiene una agenda de todo el día de hoy, para poder validar en cualquier momento. */
    private void inscripcion(String estado) {
        when(inscripcionesClient.buscar(5L)).thenReturn(Optional.of(new InscripcionRemota(5L, 10L, ESTUDIANTE, estado)));
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        AgendaRemota agenda = new AgendaRemota(20L, 10L, hoy, hoy, LocalTime.MIN, LocalTime.MAX);
        when(agendasClient.buscarPorEvento(10L)).thenReturn(List.of(agenda));
        when(agendasClient.buscar(20L)).thenReturn(Optional.of(agenda));
    }

    private String generar() throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":5}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ESTUDIANTE, "ESTUDIANTE")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private static String bearer(long usuarioId, String rol) {
        Instant ahora = Instant.now();
        return "Bearer " + Jwts.builder()
                .subject("prueba@itch.edu.mx")
                .claim("usuarioId", usuarioId)
                .claim("rol", rol)
                .claim("tipo", "ACCESS")
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
