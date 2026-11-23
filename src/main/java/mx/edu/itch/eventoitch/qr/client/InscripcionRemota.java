package mx.edu.itch.eventoitch.qr.client;

/**
 * Datos de una inscripción de ms-inscripciones que necesita este servicio.
 * PENDIENTE: confirmar nombres de campos con el contrato de ms-inscripciones.
 */
public record InscripcionRemota(Long id, Long eventoId, Long estudianteId, String estado) {

    private static final String INSCRITO = "INSCRITO";

    public boolean estaInscrito() {
        return INSCRITO.equals(estado);
    }
}
