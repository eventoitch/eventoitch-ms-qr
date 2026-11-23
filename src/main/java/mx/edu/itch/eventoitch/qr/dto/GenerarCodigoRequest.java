package mx.edu.itch.eventoitch.qr.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GenerarCodigoRequest(@NotNull @Positive Long inscripcionId) {
}
