import javax.swing.table.AbstractTableModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Modelo de tabla que expone los medicamentos con tipos propios (para ordenar bien). */
public class ModeloInventario extends AbstractTableModel {
    public static final String[] COLUMNAS = {"ID", "Medicamento", "Categoría", "Precio", "Stock", "Vencimiento", "Estado", "Almacén"};
    private List<Medicamento> filas = new ArrayList<>();
    private int maxStock = 1;

    public void setDatos(List<Medicamento> datos) {
        filas = new ArrayList<>(datos);
        maxStock = filas.stream().mapToInt(Medicamento::getCantidad).max().orElse(1);
        if (maxStock < 1) maxStock = 1;
        fireTableDataChanged();
    }

    public Medicamento get(int i) { return filas.get(i); }
    public int getMaxStock() { return maxStock; }
    public List<Medicamento> getFilas() { return filas; }

    @Override public int getRowCount() { return filas.size(); }
    @Override public int getColumnCount() { return COLUMNAS.length; }
    @Override public String getColumnName(int c) { return COLUMNAS[c]; }

    @Override public Class<?> getColumnClass(int c) {
        return switch (c) {
            case 0, 4 -> Integer.class;
            case 3 -> Double.class;
            case 5 -> LocalDate.class;
            case 6 -> Estado.class;
            default -> String.class;
        };
    }

    @Override public Object getValueAt(int r, int c) {
        Medicamento m = filas.get(r);
        return switch (c) {
            case 0 -> m.getId();
            case 1 -> m.getNombre();
            case 2 -> m.getCategoria();
            case 3 -> m.getPrecio();
            case 4 -> m.getCantidad();
            case 5 -> m.getFechaVencimiento();
            case 6 -> Estado.de(m);
            default -> m.getUbicacion();
        };
    }

    @Override public boolean isCellEditable(int r, int c) { return false; }
}
