import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class Main {
    /** Base de datos principal (SQLite, un solo archivo). */
    private static final String ARCHIVO_BD = "farmastock.db";
    /** Respaldo legible en CSV; se actualiza tras cada cambio. */
    private static final String ARCHIVO_CSV = "medicamentos.csv";

    public static void main(String[] args) {
        // Suavizado de texto y escalado correcto en pantallas de alta resolucion
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        Path bd = Paths.get(ARCHIVO_BD);
        Path csv = Paths.get(ARCHIVO_CSV);
        // Solo se migra el CSV la primera vez (cuando la base aun no existe). Asi un medicamento
        // eliminado no vuelve a aparecer en cada arranque.
        boolean primeraVez = !Files.exists(bd);

        InventarioController controlador;
        try {
            controlador = new InventarioController(new RepositorioSqlite(bd));
        } catch (PersistenciaException ex) {
            JOptionPane.showMessageDialog(null,
                    "No se pudo abrir la base de datos:\n" + ex.getMessage(),
                    "FarmaStock", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (primeraVez && Files.exists(csv)) {
            List<String> errores = new ArrayList<>();
            try {
                int cargados = controlador.cargarCSV(csv.toString(), errores);
                System.out.println("Migracion: " + cargados + " medicamento(s) importados desde " + ARCHIVO_CSV);
                errores.forEach(e -> System.out.println("Advertencia: " + e));
            } catch (IOException | PersistenciaException ex) {
                System.err.println("No se pudo migrar " + ARCHIVO_CSV + ": " + ex.getMessage());
            }
        }

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception ignored) { }
            estilizarGlobal();
            new LoginFrame(controlador, ARCHIVO_CSV).setVisible(true);
        });
    }

    /* Ajustes globales de apariencia (tooltips). */
    private static void estilizarGlobal() {
        UIManager.put("ToolTip.font", Tema.normal(12));
        UIManager.put("ToolTip.background", new java.awt.Color(0x12262B));
        UIManager.put("ToolTip.foreground", java.awt.Color.WHITE);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("PopupMenu.background", java.awt.Color.WHITE);
        ToolTipManager.sharedInstance().setInitialDelay(350);
    }
}
