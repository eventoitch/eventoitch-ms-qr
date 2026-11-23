package mx.edu.itch.eventoitch.qr.security;

import mx.edu.itch.eventoitch.qr.entity.TipoUsuario;

/**
 * Identidad extraída de un access token válido.
 */
public record UsuarioAutenticado(Long usuarioId, String username, TipoUsuario rol) {
}
