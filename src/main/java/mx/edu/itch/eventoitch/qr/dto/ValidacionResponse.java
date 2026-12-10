package mx.edu.itch.eventoitch.qr.dto;

import java.time.Instant;

/**
 * A quién pertenece un código: resultado de validarlo (ms-asistencias lo usa para registrar la entrada) o de
 * consultarlo desde el escáner. {@code fechaUso} es null mientras no se haya usado.
 */
public record ValidacionResponse(Long codigoQrId, Long inscripcionId, Long estudianteId, Instant fechaUso) {
}
