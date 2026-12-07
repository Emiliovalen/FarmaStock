import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Barras de desplazamiento delgadas y modernas. */
public final class Scroll {
    private Scroll() { }

    public static JScrollPane de(Component c) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        estilizar(sp);
        return sp;
    }

    public static void estilizar(JScrollPane sp) {
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUI(new Ui());
        sp.getVerticalScrollBar().setUnitIncrement(20);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getHorizontalScrollBar().setUI(new Ui());
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 12));
        sp.setWheelScrollingEnabled(true);
    }

    private static final class Ui extends BasicScrollBarUI {
        private boolean hover;

        @Override protected void installDefaults() { super.installDefaults(); }

        @Override protected void installListeners() {
            super.installListeners();
            scrollbar.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; scrollbar.repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; scrollbar.repaint(); }
            });
        }

        @Override protected JButton createDecreaseButton(int o) { return vacio(); }
        @Override protected JButton createIncreaseButton(int o) { return vacio(); }

        private JButton vacio() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }

        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g = Tema.calidad(g0);
            boolean vertical = scrollbar.getOrientation() == Adjustable.VERTICAL;
            int grosor = hover || isDragging ? 8 : 6;
            double x = vertical ? r.x + (r.width - grosor) / 2.0 : r.x;
            double y = vertical ? r.y : r.y + (r.height - grosor) / 2.0;
            double w = vertical ? grosor : r.width;
            double h = vertical ? r.height : grosor;
            g.setColor(hover || isDragging ? new Color(0x9FB0B7) : new Color(0xC5D1D6));
            g.fill(new RoundRectangle2D.Double(x, y + (vertical ? 2 : 0), w, h - (vertical ? 4 : 0), grosor, grosor));
            g.dispose();
        }
    }
}
