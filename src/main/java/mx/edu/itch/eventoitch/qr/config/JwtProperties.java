package mx.edu.itch.eventoitch.qr.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param secreto secreto HS256 compartido con ms-autenticacion; viene de la variable JWT_SECRET
 */
@Validated
@ConfigurationProperties(prefix = "seguridad.jwt")
public record JwtProperties(@NotBlank String secreto) {
}
