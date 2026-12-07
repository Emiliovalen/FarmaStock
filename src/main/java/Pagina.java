import javax.swing.*;
import java.awt.*;

/** Base de las páginas de contenido de la aplicación. */
public abstract class Pagina extends JPanel {
    protected final Acciones app;

    protected Pagina(Acciones app) {
        super(new BorderLayout());
        this.app = app;
        setOpaque(false);
    }

    /** Recalcula la información mostrada. */
    public abstract void actualizar();

    /** Se llama cuando la página pasa a ser visible (para reiniciar animaciones). */
    public void alMostrar() { }

    /** Encabezado estándar: título a la izquierda y acciones a la derecha. */
    protected static JComponent encabezado(String titulo, String subtitulo, JComponent... acciones) {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 8, 14, 8));
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(titulo);
        t.setFont(Tema.negrita(26));
        t.setForeground(Tema.TEXTO);
        t.setAlignmentX(0f);
        JLabel s = new JLabel(subtitulo);
        s.setFont(Tema.normal(14));
        s.setForeground(Tema.TEXTO_SUAVE);
        s.setAlignmentX(0f);
        textos.add(t);
        textos.add(Box.createVerticalStrut(4));
        textos.add(s);
        p.add(textos, BorderLayout.CENTER);
        if (acciones.length > 0) {
            JPanel a = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            a.setOpaque(false);
            for (JComponent c : acciones) a.add(c);
            JPanel envoltura = new JPanel(new GridBagLayout());
            envoltura.setOpaque(false);
            envoltura.add(a);
            p.add(envoltura, BorderLayout.EAST);
        }
        return p;
    }

    /** Panel vertical que sigue el ancho del viewport (para usar dentro de un JScrollPane). */
    public static class Vertical extends JPanel implements Scrollable {
        public Vertical() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Une dos componentes en una fila proporcional (a:b) con altura uniforme. */
    protected static JPanel fila(JComponent a, double pesoA, JComponent b, double pesoB) {
        JPanel p = Formularios.fila(0, new double[]{pesoA, pesoB}, a, b);
        p.setAlignmentX(0f);
        return p;
    }
}
