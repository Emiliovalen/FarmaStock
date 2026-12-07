import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** Ventana principal de FarmaStock. Todo el contenido vive en {@link PanelApp}. */
public class VentanaInventario extends JFrame {

    public VentanaInventario(InventarioController controlador, String rutaCsv) {
        setTitle("FarmaStock · Control de inventario");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setIconImages(List.of(Iconos.logoImagen(32), Iconos.logoImagen(64), Iconos.logoImagen(128), Iconos.logoImagen(256)));

        PanelApp panel = new PanelApp(controlador, rutaCsv, () -> {
            dispose();
            new LoginFrame(controlador, rutaCsv).setVisible(true);
        });
        setContentPane(panel);

        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int w = Math.min(1320, pantalla.width - 40), h = Math.min(820, pantalla.height - 40);
        setSize(w, h);
        setMinimumSize(new Dimension(Math.min(1100, w), Math.min(700, h)));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                panel.salir(() -> { dispose(); System.exit(0); });
            }
        });
    }
}
