import java.util.List;

/**
 * Contrato de almacenamiento del inventario. El controlador depende de esta interfaz,
 * no de SQLite, así que el motor de base de datos se puede cambiar sin tocar la lógica.
 */
public interface RepositorioMedicamentos {

    /** Todos los medicamentos guardados, ordenados por id. */
    List<Medicamento> listar();

    /** Guarda un medicamento nuevo. Lanza PersistenciaException si el id ya existe. */
    void insertar(Medicamento medicamento);

    /** Actualiza los datos del medicamento con el mismo id. */
    void actualizar(Medicamento medicamento);

    /** Elimina el medicamento con ese id. */
    void eliminar(int id);

    /** Sustituye todo el contenido de forma atómica: si algo falla, no cambia nada. */
    void reemplazarTodo(List<Medicamento> medicamentos);

    /** Repositorio sin persistencia: el inventario existe solo mientras dure la ejecución. */
    static RepositorioMedicamentos volatil() {
        return new RepositorioMedicamentos() {
            @Override public List<Medicamento> listar() { return List.of(); }
            @Override public void insertar(Medicamento medicamento) { }
            @Override public void actualizar(Medicamento medicamento) { }
            @Override public void eliminar(int id) { }
            @Override public void reemplazarTodo(List<Medicamento> medicamentos) { }
        };
    }
}
