package mx.edu.itch.eventoitch.qr.config;

import mx.edu.itch.eventoitch.qr.security.JwtAuthenticationFilter;
import mx.edu.itch.eventoitch.qr.security.JwtService;
import mx.edu.itch.eventoitch.qr.security.ManejadorErroresSeguridad;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Seguridad sin estado basada en JWT: todo exige un access token salvo health e info. Los permisos por
 * rol se declaran con {@code @PreAuthorize} en el controlador.
 * Activa salvo que {@code seguridad.jwt.habilitada=false}; ver {@link SinSeguridadConfig}.
 */
@Configuration
@ConditionalOnProperty(name = "seguridad.jwt.habilitada", havingValue = "true", matchIfMissing = true)
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                            ManejadorErroresSeguridad manejadorErrores) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(manejadorErrores)
                        .accessDeniedHandler(manejadorErrores))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, manejadorErrores),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
