package mx.edu.itch.eventoitch.qr.service.impl;

import mx.edu.itch.eventoitch.qr.client.AgendaRemota;
import mx.edu.itch.eventoitch.qr.client.AgendasClient;
import mx.edu.itch.eventoitch.qr.client.InscripcionRemota;
import mx.edu.itch.eventoitch.qr.client.InscripcionesClient;
import mx.edu.itch.eventoitch.qr.config.QrProperties;
import mx.edu.itch.eventoitch.qr.entity.CodigoQr;
import mx.edu.itch.eventoitch.qr.entity.EstadoRegistro;
import mx.edu.itch.eventoitch.qr.entity.TipoUsuario;
import mx.edu.itch.eventoitch.qr.exception.ConflictoException;
import mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException;
import mx.edu.itch.eventoitch.qr.repository.CodigoQrRepository;
import mx.edu.itch.eventoitch.qr.security.UsuarioAutenticado;
import mx.edu.itch.eventoitch.qr.service.GeneradorQr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodigoQrServiceImplTest {

    /** 23 de octubre de 2026 a las 12:00 en Chilpancingo (UTC-6). */
    private static final Instant AHORA = Instant.parse("2026-10-23T18:00:00Z");
    private static final LocalDate HOY = LocalDate.of(2026, 10, 23);
    private static final UsuarioAutenticado ESTUDIANTE = new UsuarioAutenticado(7L, "ana@itch.edu.mx", TipoUsuario.ESTUDIANTE);
    private static final QrProperties PROPIEDADES = new QrProperties(300, "America/Mexico_City", Duration.ofMinutes(30));

    @Mock
    private CodigoQrRepository repository;
    @Mock
    private InscripcionesClient inscripcionesClient;
    @Mock
    private AgendasClient agendasClient;

    private final GeneradorQr generador = new GeneradorQr(PROPIEDADES);
    private CodigoQrServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CodigoQrServiceImpl(repository, inscripcionesClient, agendasClient, generador, PROPIEDADES,
                Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    @Test
    void generarUsaLaAgendaMasProximaQueNoHaTerminadoYExpiraAlFinal() {
        inscrito();
        when(agendasClient.buscarPorEvento(10L)).thenReturn(List.of(
                agenda(1L, HOY.minusDays(2), HOY.minusDays(1), "09:00", "11:00"),
                agenda(3L, HOY.plusDays(5), HOY.plusDays(5), "09:00", "11:00"),
                agenda(2L, HOY, HOY.plusDays(1), "16:00", "18:00")));
        when(repository.save(any(CodigoQr.class))).thenAnswer(inv -> inv.getArgument(0));

        service.generar(5L, ESTUDIANTE);

        verify(repository).save(argThat(codigo ->
                codigo.getAgendaId() == 2L
                        && codigo.getFechaExpiracion().equals(Instant.parse("2026-10-25T00:00:00Z"))));
    }

    @Test
    void generarSinAgendaVigenteResponde409() {
        inscrito();
        when(agendasClient.buscarPorEvento(10L)).thenReturn(List.of(agenda(1L, HOY.minusDays(1), HOY.minusDays(1), "09:00", "11:00")));

        assertThatThrownBy(() -> service.generar(5L, ESTUDIANTE))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El evento no tiene una agenda vigente; no se puede generar el código QR");
        verify(repository, never()).save(any());
    }

    @Test
    void generarConCodigoYaUsadoResponde409YNoDaDeBajaElUsado() {
        inscrito();
        when(repository.existsByInscripcionIdAndFueUsadoTrue(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.generar(5L, ESTUDIANTE))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La inscripción ya registró su entrada con el código QR");
        verify(repository, never()).desactivarPorInscripcion(anyLong());
        verify(repository, never()).save(any());
    }

    @Test
    void validarDentroDeLaToleranciaMarcaComoUsado() {
        CodigoQr codigoQr = codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.of(agenda(2L, HOY, HOY, "12:20", "14:00")));
        when(repository.marcarUsado(1L, AHORA)).thenReturn(1);
        when(repository.buscarActivo(1L)).thenReturn(codigoQr);

        service.validar("abc");

        verify(repository).marcarUsado(1L, AHORA);
        assertThat(codigoQr.getFechaExpiracion()).isEqualTo(Instant.parse("2026-10-23T20:00:00Z"));
    }

    @Test
    void validarAntesDelHorarioResponde409() {
        codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.of(agenda(2L, HOY, HOY, "16:00", "18:00")));

        assertThatThrownBy(() -> service.validar("abc"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El código QR solo se puede validar de 15:30 a 18:00");
        verify(repository, never()).marcarUsado(anyLong(), any());
    }

    @Test
    void validarEnUnDiaSinEventoResponde409() {
        codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.of(agenda(2L, HOY.plusDays(1), HOY.plusDays(2), "09:00", "18:00")));

        assertThatThrownBy(() -> service.validar("abc"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El evento no se realiza hoy: su agenda es del 2026-10-24 al 2026-10-25");
    }

    @Test
    void codigoDeAgendaTerminadaExpiraYNoSeMarcaComoUsado() {
        codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.of(agenda(2L, HOY.minusDays(1), HOY.minusDays(1), "09:00", "11:00")));

        assertThatThrownBy(() -> service.validar("abc"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El código QR expiró: la agenda del evento ya terminó");
        verify(repository, never()).marcarUsado(anyLong(), any());
    }

    @Test
    void agendaDadaDeBajaResponde409() {
        codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validar("abc"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La agenda del evento ya no está activa");
    }

    @Test
    void siOtraPeticionLoUsaPrimeroResponde409() {
        codigoEnRepositorio();
        when(agendasClient.buscar(2L)).thenReturn(Optional.of(agenda(2L, HOY, HOY, "11:00", "14:00")));
        when(repository.marcarUsado(1L, AHORA)).thenReturn(0);

        assertThatThrownBy(() -> service.validar("abc"))
                .isInstanceOf(ConflictoException.class).hasMessage("El código QR ya fue utilizado");
    }

    @Test
    void consultarDevuelveLaInscripcionSinMarcarloComoUsado() {
        CodigoQr codigoQr = codigoEnRepositorio();
        codigoQr.setInscripcionId(5L);
        codigoQr.setEstudianteId(7L);

        assertThat(service.consultar(" abc ").inscripcionId()).isEqualTo(5L);

        verify(repository, never()).marcarUsado(anyLong(), any());
    }

    @Test
    void consultarUnCodigoInexistenteResponde404() {
        when(repository.findByCodigoHashAndEstatus(generador.hash("otro"), EstadoRegistro.ACTIVO))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consultar("otro"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("El código QR no es válido");
    }

    private void inscrito() {
        when(inscripcionesClient.buscar(5L)).thenReturn(Optional.of(new InscripcionRemota(5L, 10L, 7L, "INSCRITO")));
    }

    private CodigoQr codigoEnRepositorio() {
        CodigoQr codigoQr = new CodigoQr();
        codigoQr.setId(1L);
        codigoQr.setAgendaId(2L);
        when(repository.findByCodigoHashAndEstatus(generador.hash("abc"), EstadoRegistro.ACTIVO))
                .thenReturn(Optional.of(codigoQr));
        return codigoQr;
    }

    private static AgendaRemota agenda(Long id, LocalDate desde, LocalDate hasta, String horaInicio, String horaFin) {
        return new AgendaRemota(id, 10L, desde, hasta, LocalTime.parse(horaInicio), LocalTime.parse(horaFin));
    }
}
