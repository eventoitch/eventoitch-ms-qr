package mx.edu.itch.eventoitch.qr.exception;

/**
 * La operación no es posible por el estado actual del recurso (código usado o expirado, inscripción no activa).
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
