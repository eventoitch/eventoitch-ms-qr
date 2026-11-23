package mx.edu.itch.eventoitch.qr.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.ZoneId;

/**
 * @param tamanoImagen      ancho y alto de la imagen PNG, en píxeles
 * @param zonaHoraria       zona en la que están expresadas las fechas y horas de ms-agenda
 * @param toleranciaEntrada cuánto antes de la hora de inicio se puede validar el código en la entrada
 */
@Validated
@ConfigurationProperties(prefix = "qr")
public record QrProperties(@Min(100) int tamanoImagen, @NotBlank String zonaHoraria, @NotNull Duration toleranciaEntrada) {

    public ZoneId zona() {
        return ZoneId.of(zonaHoraria);
    }
}
