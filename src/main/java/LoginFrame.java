import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Ventana de acceso al sistema. */
public class LoginFrame extends JFrame {

    public LoginFrame(InventarioController controlador, String rutaCsv) {
        setTitle("FarmaStock · Acceso");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImages(List.of(Iconos.logoImagen(32), Iconos.logoImagen(64), Iconos.logoImagen(128), Iconos.logoImagen(256)));
        PanelLogin panel = new PanelLogin(() -> {
            dispose();
            new VentanaInventario(controlador, rutaCsv).setVisible(true);
        }, this::sacudir);
        setContentPane(panel);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) { panel.enfocar(); }
        });
    }

    /** Pequeña sacudida de la ventana cuando las credenciales son incorrectas. */
    private void sacudir() {
        final Point origen = getLocation();
        final int[] pasos = {-10, 10, -8, 8, -5, 5, -2, 2, 0};
        final int[] i = {0};
        Timer t = new Timer(28, null);
        t.addActionListener(e -> {
            setLocation(origen.x + pasos[i[0]++], origen.y);
            if (i[0] >= pasos.length) t.stop();
        });
        t.start();
    }
}
