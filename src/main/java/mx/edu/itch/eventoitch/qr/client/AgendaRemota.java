package mx.edu.itch.eventoitch.qr.client;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Agenda de un evento en ms-agenda: un rango de días con el mismo horario diario. El resto de los campos de la
 * respuesta se ignoran.
 *
 * @param fechaInicio primer día de la agenda
 * @param fechaFin    último día (igual a fechaInicio si es de un solo día)
 * @param horaInicio  hora en que empieza el evento cada día
 * @param horaFin     hora en que termina el evento cada día
 */
public record AgendaRemota(Long idAgenda, Long eventoId, LocalDate fechaInicio, LocalDate fechaFin,
                           LocalTime horaInicio, LocalTime horaFin) {

    /** Momento en que empieza la agenda (primer día, hora de inicio). */
    public Instant inicio(ZoneId zona) {
        return fechaInicio.atTime(horaInicio).atZone(zona).toInstant();
    }

    /** Momento en que termina la agenda (último día, hora de fin); es la expiración del código QR. */
    public Instant fin(ZoneId zona) {
        return fechaFin.atTime(horaFin).atZone(zona).toInstant();
    }
}
