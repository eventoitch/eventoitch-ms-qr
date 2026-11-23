package mx.edu.itch.eventoitch.qr.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * @param agendaId agenda del evento que define cuándo se puede validar el código
 * @param codigo texto contenido en el QR; solo viene al generarlo porque no se guarda en la base de datos
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CodigoQrResponse(
        Long id,
        Long inscripcionId,
        Long estudianteId,
        Long agendaId,
        String codigo,
        String qrImagenBase64,
        Instant fechaGeneracion,
        Instant fechaExpiracion,
        boolean fueUsado
) {
}
