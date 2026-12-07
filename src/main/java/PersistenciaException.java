/**
 * Error al leer o escribir la base de datos.
 * Es una excepción no verificada para no cambiar las firmas de los métodos de la interfaz.
 */
public class PersistenciaException extends RuntimeException {
    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
