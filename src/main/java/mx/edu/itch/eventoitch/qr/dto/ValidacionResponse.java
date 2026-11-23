package mx.edu.itch.eventoitch.qr.dto;

import java.time.Instant;

/**
 * Resultado de una validación exitosa; ms-asistencias lo usa para registrar la entrada.
 */
public record ValidacionResponse(Long codigoQrId, Long inscripcionId, Long estudianteId, Instant fechaUso) {
}
