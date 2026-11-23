package mx.edu.itch.eventoitch.qr.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import mx.edu.itch.eventoitch.qr.config.JwtProperties;
import mx.edu.itch.eventoitch.qr.entity.TipoUsuario;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Valida los access tokens emitidos por ms-autenticacion. Este servicio nunca emite tokens y rechaza
 * refresh tokens y tokens de servicio.
 */
@Service
public class JwtService {

    private static final String TIPO_ACCESS = "ACCESS";

    private final SecretKey clave;

    /**
     * @throws io.jsonwebtoken.security.WeakKeyException si el secreto tiene menos de 256 bits
     */
    public JwtService(JwtProperties properties) {
        this.clave = Keys.hmacShaKeyFor(properties.secreto().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * @throws JwtException si el token está mal formado, mal firmado, expirado, no es ACCESS o le faltan claims
     */
    public UsuarioAutenticado validarAccess(String token) {
        Claims claims = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        if (!TIPO_ACCESS.equals(claims.get("tipo", String.class))) {
            throw new JwtException("Se esperaba un access token");
        }
        Number usuarioId = claims.get("usuarioId", Number.class);
        String rol = claims.get("rol", String.class);
        if (usuarioId == null || rol == null) {
            throw new JwtException("El token no contiene usuarioId o rol");
        }
        try {
            return new UsuarioAutenticado(usuarioId.longValue(), claims.getSubject(), TipoUsuario.valueOf(rol));
        } catch (IllegalArgumentException e) {
            throw new JwtException("Rol desconocido en el token: " + rol);
        }
    }
}
