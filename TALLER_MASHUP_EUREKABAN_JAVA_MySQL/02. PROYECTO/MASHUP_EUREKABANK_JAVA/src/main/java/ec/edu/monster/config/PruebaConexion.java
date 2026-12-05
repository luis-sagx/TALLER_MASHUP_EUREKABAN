package ec.edu.monster.config;

import ec.edu.monster.model.Cliente;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.model.Usuario;
import jakarta.persistence.EntityManager;
import java.util.List;

/**
 * Prueba de conexión (Tabla 12 del taller): inicializa Hibernate, valida el
 * esquema contra MySQL y consulta clientes, usuarios, cuentas y movimientos.
 *
 * Ejecutar: mvnw compile exec:java  (con EUREKA_DB_URL / USER / PASSWORD definidas)
 */
public class PruebaConexion {

    public static void main(String[] args) {
        EntityManager em = null;
        try {
            em = JpaUtil.getEntityManager();
            System.out.println("\n[OK] EntityManagerFactory creada y esquema validado (hbm2ddl=validate)");

            List<Cliente> clientes = em.createQuery("SELECT c FROM Cliente c", Cliente.class).getResultList();
            System.out.println("[OK] Clientes: " + clientes.size());
            clientes.forEach(c -> System.out.println("     - " + c.getIdentificacion() + " " + c.getNombreCompleto()));

            List<Usuario> usuarios = em.createQuery(
                "SELECT u FROM Usuario u JOIN FETCH u.cliente", Usuario.class).getResultList();
            System.out.println("[OK] Usuarios: " + usuarios.size());
            usuarios.forEach(u -> System.out.println("     - " + u.getUsername() + " (" + u.getRol() + ") -> "
                + u.getCliente().getNombreCompleto()));

            List<Cuenta> cuentas = em.createQuery(
                "SELECT c FROM Cuenta c JOIN FETCH c.cliente", Cuenta.class).getResultList();
            System.out.println("[OK] Cuentas: " + cuentas.size());
            cuentas.forEach(c -> System.out.println("     - " + c.getNumeroCuenta() + " " + c.getTipo()
                + " " + c.getSaldo() + " " + c.getMoneda() + " -> " + c.getCliente().getNombreCompleto()));

            List<Movimiento> movimientos = em.createQuery(
                "SELECT m FROM Movimiento m", Movimiento.class).getResultList();
            System.out.println("[OK] Movimientos: " + movimientos.size());
            movimientos.forEach(m -> System.out.println("     - " + m.getFecha() + " " + m.getTipo()
                + " " + m.getValor() + " saldo=" + m.getSaldoResultante()));

            System.out.println("\nCONEXION EXITOSA\n");
        } catch (Throwable e) {
            System.err.println("\nERROR DE CONEXION: " + e);
            Throwable causa = e.getCause();
            while (causa != null) {
                System.err.println("  causado por: " + causa);
                causa = causa.getCause();
            }
            System.exit(1);
        } finally {
            if (em != null) {
                em.close();
            }
            JpaUtil.close();
        }
    }
}
