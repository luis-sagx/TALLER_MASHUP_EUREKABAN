package ec.edu.monster.service;

import ec.edu.monster.model.Agencia;
import java.math.BigDecimal;

/**
 * Datos de una agencia que se envían al navegador. El taller recomienda un DTO
 * en lugar de serializar la entidad JPA: así no se exponen campos internos.
 */
public record AgenciaDTO(
    Long idAgencia,
    String codigo,
    String nombre,
    String direccion,
    String ciudad,
    String provincia,
    String telefono,
    String correo,
    BigDecimal latitud,
    BigDecimal longitud,
    String horario,
    String servicios
) {
    public static AgenciaDTO de(Agencia a) {
        return new AgenciaDTO(
            a.getIdAgencia(), a.getCodigo(), a.getNombre(), a.getDireccion(),
            a.getCiudad(), a.getProvincia(), a.getTelefono(), a.getCorreo(),
            a.getLatitud(), a.getLongitud(), a.getHorario(), a.getServicios()
        );
    }
}
