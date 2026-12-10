package mx.edu.itch.eventoitch.qr.service;

import mx.edu.itch.eventoitch.qr.dto.CodigoQrResponse;
import mx.edu.itch.eventoitch.qr.dto.ValidacionResponse;
import mx.edu.itch.eventoitch.qr.security.UsuarioAutenticado;

/**
 * Generación y validación de los códigos QR de acceso a eventos.
 */
public interface CodigoQrService {

    /**
     * Genera un código nuevo para la inscripción y da de baja los anteriores. Regenerar sirve para reponer un código
     * perdido; una vez que la inscripción registró su entrada ya no se emiten más, porque el código sirve una sola vez
     * por evento.
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si la inscripción no existe
     * @throws mx.edu.itch.eventoitch.qr.exception.ConflictoException si la inscripción no está INSCRITO, si ya usó
     *         su código o si el evento no tiene una agenda vigente
     * @throws org.springframework.security.access.AccessDeniedException si un estudiante pide el código de otro
     * @throws feign.FeignException si ms-inscripciones no responde
     */
    CodigoQrResponse generar(Long inscripcionId, UsuarioAutenticado usuario);

    /**
     * Valida el texto leído del QR y lo marca como usado; un código solo se puede validar una vez.
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si el código no existe o fue dado de baja
     * @throws mx.edu.itch.eventoitch.qr.exception.ConflictoException si ya se usó o expiró
     */
    ValidacionResponse validar(String codigo);

    /**
     * Identifica a quién pertenece el texto leído del QR sin marcarlo como usado, para que el escáner de la entrada
     * sepa qué inscripción registrar. Responde también códigos ya usados ({@code fechaUso} con valor).
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si el código no existe o fue dado de baja
     */
    ValidacionResponse consultar(String codigo);

    /**
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    CodigoQrResponse obtener(Long id, UsuarioAutenticado usuario);

    /**
     * Código vigente de una inscripción, para mostrarlo de nuevo en la app.
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si la inscripción no tiene código activo
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    CodigoQrResponse obtenerPorInscripcion(Long inscripcionId, UsuarioAutenticado usuario);

    /**
     * Imagen PNG del código.
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    byte[] imagen(Long id, UsuarioAutenticado usuario);

    /**
     * Baja lógica (estatus 0): el código deja de ser válido.
     *
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     */
    void eliminar(Long id);
}
