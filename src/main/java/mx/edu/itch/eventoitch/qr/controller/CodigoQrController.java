package mx.edu.itch.eventoitch.qr.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.edu.itch.eventoitch.qr.dto.CodigoQrResponse;
import mx.edu.itch.eventoitch.qr.dto.GenerarCodigoRequest;
import mx.edu.itch.eventoitch.qr.dto.ValidacionResponse;
import mx.edu.itch.eventoitch.qr.dto.ValidarCodigoRequest;
import mx.edu.itch.eventoitch.qr.security.UsuarioAutenticado;
import mx.edu.itch.eventoitch.qr.service.CodigoQrService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * API de códigos QR de acceso. El estudiante genera y consulta los suyos; ORGANIZADOR y ADMINISTRADOR
 * validan en la entrada del evento y pueden ver cualquiera.
 */
@RestController
@RequestMapping("/api/v1/codigos-qr")
@RequiredArgsConstructor
public class CodigoQrController {

    private final CodigoQrService service;

    /**
     * Genera el código QR de una inscripción en estado INSCRITO (escenario 5). Cada llamada invalida el
     * código anterior, para que solo haya uno vigente. El estudiante solo puede generar los suyos.
     *
     * @param request id de la inscripción en ms-inscripciones
     * @param usuario identidad extraída del access token
     * @return 201 con el código, su imagen en Base64 y el header {@code Location}; el texto {@code codigo}
     *         solo viene en esta respuesta
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si la inscripción no existe
     * @throws mx.edu.itch.eventoitch.qr.exception.ConflictoException si la inscripción no está INSCRITO
     * @throws org.springframework.security.access.AccessDeniedException si un estudiante pide el código de otro
     * @throws feign.FeignException si ms-inscripciones no responde
     */
    @PostMapping
    public ResponseEntity<CodigoQrResponse> generar(@Valid @RequestBody GenerarCodigoRequest request,@AuthenticationPrincipal UsuarioAutenticado usuario) {
        CodigoQrResponse codigo = service.generar(request.inscripcionId(), usuario);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(codigo.id()).toUri();
        return ResponseEntity.created(ubicacion).body(codigo);
    }

    /**
     * Valida el texto leído del QR en la entrada del evento y lo marca como usado; un código solo se valida
     * una vez. Solo ORGANIZADOR y ADMINISTRADOR (lo llama ms-asistencias al registrar la entrada).
     *
     * @param request texto leído del QR
     * @return 200 con el id del código, la inscripción, el estudiante y la fecha de uso
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si el código no existe o fue dado de baja
     * @throws mx.edu.itch.eventoitch.qr.exception.ConflictoException si ya se usó o expiró
     */
    @PostMapping("/validaciones")
    @PreAuthorize("hasAnyRole('ORGANIZADOR', 'ADMINISTRADOR')")
    public ResponseEntity<ValidacionResponse> validar(@Valid @RequestBody ValidarCodigoRequest request) {
        return ResponseEntity.ok(service.validar(request.codigo()));
    }

    /**
     * Dice a qué inscripción pertenece el texto leído del QR sin marcarlo como usado: el escáner de la entrada lo
     * usa para saber a quién registrar antes de pedir la asistencia. Solo ORGANIZADOR y ADMINISTRADOR.
     *
     * @param request texto leído del QR
     * @return 200 con el id del código, la inscripción, el estudiante y la fecha de uso (null si no se ha usado)
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si el código no existe o fue dado de baja
     */
    @PostMapping("/consultas")
    @PreAuthorize("hasAnyRole('ORGANIZADOR', 'ADMINISTRADOR')")
    public ResponseEntity<ValidacionResponse> consultar(@Valid @RequestBody ValidarCodigoRequest request) {
        return ResponseEntity.ok(service.consultar(request.codigo()));
    }

    /**
     * Consulta un código por su id. El estudiante solo ve los suyos; ORGANIZADOR y ADMINISTRADOR ven
     * cualquiera.
     *
     * @param id      id del código
     * @param usuario identidad extraída del access token
     * @return 200 con el código, sin el texto {@code codigo}
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    @GetMapping("/{id}")
    public ResponseEntity<CodigoQrResponse> obtener(@PathVariable Long id,
                                                    @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(service.obtener(id, usuario));
    }

    /**
     * Imagen PNG del código, para mostrarla directo en la app. Mismas reglas de acceso que la consulta por id.
     *
     * @param id      id del código
     * @param usuario identidad extraída del access token
     * @return 200 con la imagen y {@code Content-Type: image/png}
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    @GetMapping(path = "/{id}/imagen", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> imagen(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(service.imagen(id, usuario));
    }

    /**
     * Código vigente de una inscripción, para que la app lo muestre de nuevo sin conocer su id. Mismas reglas
     * de acceso que la consulta por id.
     *
     * @param inscripcionId id de la inscripción en ms-inscripciones
     * @param usuario       identidad extraída del access token
     * @return 200 con el código vigente
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si la inscripción no tiene código activo
     * @throws org.springframework.security.access.AccessDeniedException si no es suyo y no es personal del evento
     */
    @GetMapping("/inscripciones/{inscripcionId}")
    public ResponseEntity<CodigoQrResponse> obtenerPorInscripcion(@PathVariable Long inscripcionId,@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(service.obtenerPorInscripcion(inscripcionId, usuario));
    }

    /**
     * Baja lógica (estatus 0): el código deja de ser válido sin borrarse. Solo ADMINISTRADOR.
     *
     * @param id id del código
     * @return 204 sin cuerpo
     * @throws mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException si no existe
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
