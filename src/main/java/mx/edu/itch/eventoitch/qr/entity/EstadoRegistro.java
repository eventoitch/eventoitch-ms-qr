package mx.edu.itch.eventoitch.qr.entity;

/**
 * Estado lógico de un registro. Se persiste como 1 (activo) o 0 (inactivo) para cumplir la regla de
 * borrado lógico del proyecto.
 */
public enum EstadoRegistro {
    INACTIVO(0),
    ACTIVO(1);

    private final int valor;

    EstadoRegistro(int valor) {
        this.valor = valor;
    }

    public int getValor() {
        return valor;
    }

    public static EstadoRegistro desdeValor(int valor) {
        for (EstadoRegistro estado : values()) {
            if (estado.valor == valor) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado de registro desconocido: " + valor);
    }
}
