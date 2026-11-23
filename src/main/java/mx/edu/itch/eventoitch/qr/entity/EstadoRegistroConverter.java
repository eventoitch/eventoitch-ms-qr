package mx.edu.itch.eventoitch.qr.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class EstadoRegistroConverter implements AttributeConverter<EstadoRegistro, Integer> {

    @Override
    public Integer convertToDatabaseColumn(EstadoRegistro estado) {
        return estado == null ? null : estado.getValor();
    }

    @Override
    public EstadoRegistro convertToEntityAttribute(Integer valor) {
        return valor == null ? null : EstadoRegistro.desdeValor(valor);
    }
}
