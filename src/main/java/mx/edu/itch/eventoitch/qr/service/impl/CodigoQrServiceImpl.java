package mx.edu.itch.eventoitch.qr.service.impl;

import lombok.RequiredArgsConstructor;
import mx.edu.itch.eventoitch.qr.client.AgendaRemota;
import mx.edu.itch.eventoitch.qr.client.AgendasClient;
import mx.edu.itch.eventoitch.qr.client.InscripcionRemota;
import mx.edu.itch.eventoitch.qr.client.InscripcionesClient;
import mx.edu.itch.eventoitch.qr.config.QrProperties;
import mx.edu.itch.eventoitch.qr.dto.CodigoQrResponse;
import mx.edu.itch.eventoitch.qr.dto.ValidacionResponse;
import mx.edu.itch.eventoitch.qr.entity.CodigoQr;
import mx.edu.itch.eventoitch.qr.entity.EstadoRegistro;
import mx.edu.itch.eventoitch.qr.entity.TipoUsuario;
import mx.edu.itch.eventoitch.qr.exception.ConflictoException;
import mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException;
import mx.edu.itch.eventoitch.qr.mapper.CodigoQrMapper;
import mx.edu.itch.eventoitch.qr.repository.CodigoQrRepository;
import mx.edu.itch.eventoitch.qr.security.UsuarioAutenticado;
import mx.edu.itch.eventoitch.qr.service.CodigoQrService;
import mx.edu.itch.eventoitch.qr.service.GeneradorQr;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Comparator;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CodigoQrServiceImpl implements CodigoQrService {

    /** Roles que operan el evento: pueden ver cualquier código. */
    private static final Set<TipoUsuario> PERSONAL = Set.of(TipoUsuario.ADMINISTRADOR, TipoUsuario.ORGANIZADOR);
    private static final String CODIGO_INVALIDO = "El código QR no es válido";
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final CodigoQrRepository repository;
    private final InscripcionesClient inscripcionesClient;
    private final AgendasClient agendasClient;
    private final GeneradorQr generador;
    private final QrProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public CodigoQrResponse generar(Long inscripcionId, UsuarioAutenticado usuario) {
        InscripcionRemota inscripcion = inscripcionesClient.buscar(inscripcionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la inscripción con id " + inscripcionId));
        verificarAcceso(inscripcion.estudianteId(), usuario);
        if (!inscripcion.estaInscrito()) {
            throw new ConflictoException("La inscripción no está activa (estado " + inscripcion.estado() + ")");
        }
        if (repository.existsByInscripcionIdAndFueUsadoTrue(inscripcionId)) {
            throw new ConflictoException("La inscripción ya registró su entrada con el código QR");
        }

        AgendaRemota agenda = agendaVigente(inscripcion.eventoId());

        repository.desactivarPorInscripcion(inscripcionId);
        String codigo = generador.nuevoCodigo();
        CodigoQr codigoQr = repository.save(nuevoCodigoQr(inscripcion, agenda, codigo));
        return CodigoQrMapper.aResponse(codigoQr, codigo);
    }

    @Override
    @Transactional(noRollbackFor = ConflictoException.class)
    public ValidacionResponse validar(String codigo) {
        CodigoQr codigoQr = buscarPorTexto(codigo);
        Instant ahora = clock.instant();
        if (codigoQr.isFueUsado()) {
            throw new ConflictoException("El código QR ya fue utilizado");
        }
        AgendaRemota agenda = agendasClient.buscar(codigoQr.getAgendaId())
                .orElseThrow(() -> new ConflictoException("La agenda del evento ya no está activa"));
        // La agenda se lee en vivo: si el evento se reprogramó, el código sigue el horario nuevo.
        codigoQr.setFechaExpiracion(agenda.fin(properties.zona()));
        if (codigoQr.expiroEn(ahora)) {
            throw new ConflictoException("El código QR expiró: la agenda del evento ya terminó");
        }
        verificarHorario(agenda, ahora);
        if (repository.marcarUsado(codigoQr.getId(), ahora) == 0) {
            throw new ConflictoException("El código QR ya fue utilizado");
        }
        return CodigoQrMapper.aValidacion(repository.buscarActivo(codigoQr.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ValidacionResponse consultar(String codigo) {
        return CodigoQrMapper.aValidacion(buscarPorTexto(codigo));
    }

    @Override
    @Transactional(readOnly = true)
    public CodigoQrResponse obtener(Long id, UsuarioAutenticado usuario) {
        return CodigoQrMapper.aResponse(buscarConAcceso(id, usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public CodigoQrResponse obtenerPorInscripcion(Long inscripcionId, UsuarioAutenticado usuario) {
        CodigoQr codigoQr = repository
                .findFirstByInscripcionIdAndEstatusOrderByFechaGeneracionDesc(inscripcionId, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("La inscripción " + inscripcionId + " no tiene un código QR activo"));
        verificarAcceso(codigoQr.getEstudianteId(), usuario);
        return CodigoQrMapper.aResponse(codigoQr);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] imagen(Long id, UsuarioAutenticado usuario) {
        return Base64.getDecoder().decode(buscarConAcceso(id, usuario).getQrImagenBase64());
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        repository.buscarActivo(id).setEstatus(EstadoRegistro.INACTIVO);
    }

    private CodigoQr buscarPorTexto(String codigo) {
        return repository.findByCodigoHashAndEstatus(generador.hash(codigo.trim()), EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException(CODIGO_INVALIDO));
    }

    private CodigoQr buscarConAcceso(Long id, UsuarioAutenticado usuario) {
        CodigoQr codigoQr = repository.buscarActivo(id);
        verificarAcceso(codigoQr.getEstudianteId(), usuario);
        return codigoQr;
    }

    /**
     * Solo el personal o el dueño del código pueden verlo. Sin usuario (modo sin JWT, ver
     * {@code SinSeguridadConfig}) no hay a quién verificar y se permite.
     */
    private static void verificarAcceso(Long estudianteId, UsuarioAutenticado usuario) {
        if (usuario == null) {
            return;
        }
        if (!PERSONAL.contains(usuario.rol()) && !usuario.usuarioId().equals(estudianteId)) {
            throw new AccessDeniedException("El código QR pertenece a otro usuario");
        }
    }

    /**
     * Agenda que define la vigencia del código: entre las activas que aún no terminan, la que empieza primero.
     *
     * @throws ConflictoException si el evento no tiene una agenda vigente
     */
    private AgendaRemota agendaVigente(Long eventoId) {
        Instant ahora = clock.instant();
        ZoneId zona = properties.zona();
        return agendasClient.buscarPorEvento(eventoId).stream()
                .filter(agenda -> agenda.fin(zona).isAfter(ahora))
                .min(Comparator.comparing(agenda -> agenda.inicio(zona)))
                .orElseThrow(() -> new ConflictoException("El evento no tiene una agenda vigente; no se puede generar el código QR"));
    }

    /**
     * El código solo se valida en un día de la agenda y dentro de su horario, desde la tolerancia de entrada antes
     * de la hora de inicio hasta la hora de fin.
     *
     * @throws ConflictoException si se intenta validar fuera de ese día u horario
     */
    private void verificarHorario(AgendaRemota agenda, Instant ahora) {
        LocalDateTime momento = LocalDateTime.ofInstant(ahora, properties.zona());
        LocalDate hoy = momento.toLocalDate();
        if (hoy.isBefore(agenda.fechaInicio()) || hoy.isAfter(agenda.fechaFin())) {
            throw new ConflictoException("El evento no se realiza hoy: su agenda es del " + agenda.fechaInicio()
                    + " al " + agenda.fechaFin());
        }
        LocalDateTime apertura = hoy.atTime(agenda.horaInicio()).minus(properties.toleranciaEntrada());
        LocalDateTime cierre = hoy.atTime(agenda.horaFin());
        if (momento.isBefore(apertura) || !momento.isBefore(cierre)) {
            throw new ConflictoException("El código QR solo se puede validar de " + apertura.toLocalTime().format(HORA)
                    + " a " + cierre.toLocalTime().format(HORA));
        }
    }

    private CodigoQr nuevoCodigoQr(InscripcionRemota inscripcion, AgendaRemota agenda, String codigo) {
        Instant ahora = clock.instant();
        CodigoQr codigoQr = new CodigoQr();
        codigoQr.setInscripcionId(inscripcion.id());
        codigoQr.setEstudianteId(inscripcion.estudianteId());
        codigoQr.setAgendaId(agenda.idAgenda());
        codigoQr.setCodigoHash(generador.hash(codigo));
        codigoQr.setQrImagenBase64(generador.imagenBase64(codigo));
        codigoQr.setFechaGeneracion(ahora);
        codigoQr.setFechaExpiracion(agenda.fin(properties.zona()));
        return codigoQr;
    }
}
