import javax.swing.JLayeredPane;

/** Operaciones que las páginas pueden pedirle a la ventana principal. */
public interface Acciones {
    InventarioController controlador();
    JLayeredPane capas();
    void irA(String pagina);
    void agregar();
    void editar(Medicamento m);
    void vender(Medicamento m);
    void eliminar(Medicamento m);
    void guardar();
    void importar();
    void exportar();
    void notificar(String mensaje, Toast.Tipo tipo);
    /** Abre el inventario con el texto de búsqueda indicado. */
    void verEnInventario(String busqueda);
    /** Recalcula todas las páginas (tras cambios en los datos). */
    void refrescar();
}
