package mx.edu.itch.eventoitch.qr.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Registra las propiedades del servicio y el reloj (reemplazable en pruebas).
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, QrProperties.class})
public class WebConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
