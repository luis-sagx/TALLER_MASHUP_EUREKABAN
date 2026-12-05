package ec.edu.monster.repository;
import jakarta.persistence.EntityManager;
import java.util.function.Function;
public interface UnitOfWork {
    <T> T transaction(Function<EntityManager, T> action);
    <T> T read(Function<EntityManager, T> action);
}
