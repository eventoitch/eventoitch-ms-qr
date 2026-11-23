package mx.edu.itch.eventoitch.qr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param codigo texto leído del QR
 */
public record ValidarCodigoRequest(@NotBlank @Size(max = 100) String codigo) {
}
