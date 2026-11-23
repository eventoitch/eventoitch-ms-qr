package mx.edu.itch.eventoitch.qr.exception;

/**
 * No existe el recurso solicitado.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
