import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Menús contextuales con estilo moderno. */
public final class Menus {
    private Menus() { }

    public static JPopupMenu crear() {
        JPopupMenu m = new JPopupMenu();
        m.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDE), BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        m.setBackground(Color.WHITE);
        m.setOpaque(true);
        return m;
    }

    public static JMenuItem item(String texto, Iconos.Tipo icono, Color color, Runnable accion) {
        JMenuItem it = new ItemMenu(texto, icono, color);
        it.addActionListener(e -> accion.run());
        return it;
    }

    private static final class ItemMenu extends JMenuItem {
        private final Iconos.Tipo icono;
        private final Color color;

        ItemMenu(String texto, Iconos.Tipo icono, Color color) {
            super(texto);
            this.icono = icono;
            this.color = color;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(getFontMetrics(Tema.normal(13)).stringWidth(getText()) + 70, 38);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            boolean activo = getModel().isArmed() || getModel().isRollover();
            if (activo) {
                g.setColor(color == Tema.PELIGRO ? Tema.PELIGRO_SUAVE : new Color(0xEAF3F4));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 9, 9));
            }
            Iconos.de(icono, 17, color).paintIcon(this, g, 12, (h - 17) / 2);
            g.setFont(Tema.fuente(Font.BOLD, 13));
            g.setColor(color == Tema.PELIGRO ? Tema.PELIGRO : Tema.TEXTO);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), 38, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}
