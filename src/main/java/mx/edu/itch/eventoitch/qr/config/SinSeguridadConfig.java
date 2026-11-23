package mx.edu.itch.eventoitch.qr.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Modo temporal sin JWT para que el equipo pruebe sus integraciones sin emitir tokens. Se activa con
 * {@code seguridad.jwt.habilitada=false}: todas las rutas quedan abiertas y no se evalúa {@code @PreAuthorize}.
 * Sin token no hay usuario, así que se omite la verificación de dueño del código QR.
 *
 * <p>PENDIENTE: eliminar esta clase cuando los servicios del equipo ya envíen el JWT.</p>
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "seguridad.jwt.habilitada", havingValue = "false")
public class SinSeguridadConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.warn("Seguridad JWT DESACTIVADA: todos los endpoints de ms-qr están abiertos");
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
