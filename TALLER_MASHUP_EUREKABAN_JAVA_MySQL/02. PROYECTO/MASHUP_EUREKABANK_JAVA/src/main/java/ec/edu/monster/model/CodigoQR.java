package ec.edu.monster.model;

import ec.edu.monster.config.Tiempo;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "codigos_qr")
public class CodigoQR {

    /** Prefijo del contenido del QR: EUREKABANK|PAY|<token>. */
    public static final String PREFIJO = "EUREKABANK|PAY|";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_qr")
    private Long idQR;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_establecimiento", nullable = false)
    private Establecimiento establecimiento;

    @Column(nullable = false, unique = true, length = 36)
    private String token;

    private String estado;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_expiracion")
    private LocalDateTime fechaExpiracion;

    public CodigoQR() {
        // Constructor vacío requerido por JPA.
    }

    @PrePersist
    public void inicializarFecha() {
        if (fechaCreacion == null) {
            fechaCreacion = Tiempo.ahora();
        }
    }

    /** RN03/RN04: el QR existe, está ACTIVO y no ha expirado. */
    public boolean estaVigente() {
        return "ACTIVO".equals(estado)
            && (fechaExpiracion == null || fechaExpiracion.isAfter(Tiempo.ahora()));
    }

    /** Texto que se codifica en la imagen QR. */
    public String getContenido() {
        return PREFIJO + token;
    }

    public Long getIdQR() {
        return idQR;
    }

    public void setIdQR(Long idQR) {
        this.idQR = idQR;
    }

    public Establecimiento getEstablecimiento() {
        return establecimiento;
    }

    public void setEstablecimiento(Establecimiento establecimiento) {
        this.establecimiento = establecimiento;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaExpiracion() {
        return fechaExpiracion;
    }

    public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
        this.fechaExpiracion = fechaExpiracion;
    }
}
