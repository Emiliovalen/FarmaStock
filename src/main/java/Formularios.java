import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;

/** Ayudantes para armar formularios dentro de diálogos. */
public final class Formularios {
    private Formularios() { }

    /** Etiqueta pequeña encima de un campo. */
    public static JPanel campo(String etiqueta, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel l = new JLabel(etiqueta);
        l.setFont(Tema.negrita(12));
        l.setForeground(Tema.TEXTO_SUAVE);
        p.add(l, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    /** Fila con columnas proporcionales a los pesos dados. */
    public static JPanel fila(int hueco, double[] pesos, JComponent... cols) {
        JPanel p = new JPanel(new LayoutManager() {
            @Override public void addLayoutComponent(String n, Component c) { }
            @Override public void removeLayoutComponent(Component c) { }
            @Override public Dimension preferredLayoutSize(Container k) {
                int h = 0;
                for (Component c : k.getComponents()) h = Math.max(h, c.getPreferredSize().height);
                return new Dimension(100, h);
            }
            @Override public Dimension minimumLayoutSize(Container k) { return preferredLayoutSize(k); }
            @Override public void layoutContainer(Container k) {
                double total = 0;
                for (double d : pesos) total += d;
                int n = k.getComponentCount();
                int libre = k.getWidth() - hueco * (n - 1);
                int x = 0;
                for (int i = 0; i < n; i++) {
                    int w = i == n - 1 ? k.getWidth() - x : (int) Math.round(libre * pesos[i] / total);
                    k.getComponent(i).setBounds(x, 0, w, k.getHeight());
                    x += w + hueco;
                }
            }
        });
        p.setOpaque(false);
        for (JComponent c : cols) p.add(c);
        return p;
    }

    public static JPanel pila(int hueco, JComponent... filas) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < filas.length; i++) {
            if (i > 0) p.add(Box.createVerticalStrut(hueco));
            filas[i].setAlignmentX(0f);
            p.add(filas[i]);
        }
        return p;
    }

    /** Sugerencias en forma de píldoras clicables. */
    public static JComponent chips(List<String> opciones, Consumer<String> alElegir) {
        return new Chips(opciones, alElegir);
    }

    private static final class Chips extends JComponent {
        private final List<String> opciones;
        private final Consumer<String> alElegir;
        private int hover = -1;
        private int[] xs = new int[0], ws = new int[0];

        Chips(List<String> opciones, Consumer<String> alElegir) {
            this.opciones = opciones;
            this.alElegir = alElegir;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { hover = en(e.getX()); repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
                @Override public void mousePressed(MouseEvent e) { int i = en(e.getX()); if (i >= 0) alElegir.accept(opciones.get(i)); }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
        }

        private void medir() {
            FontMetrics fm = getFontMetrics(Tema.negrita(12));
            xs = new int[opciones.size()];
            ws = new int[opciones.size()];
            int x = 0;
            for (int i = 0; i < opciones.size(); i++) {
                ws[i] = Math.min(170, fm.stringWidth(opciones.get(i)) + 22);
                xs[i] = x;
                x += ws[i] + 8;
            }
        }

        private int en(int x) {
            medir();
            for (int i = 0; i < xs.length; i++) if (x >= xs[i] && x < xs[i] + ws[i]) return i;
            return -1;
        }

        @Override public Dimension getPreferredSize() { return new Dimension(100, opciones.isEmpty() ? 0 : 30); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, opciones.isEmpty() ? 0 : 30); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            medir();
            g.setFont(Tema.negrita(12));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < opciones.size(); i++) {
                if (xs[i] + ws[i] > getWidth()) break;
                g.setColor(hover == i ? Tema.PRIMARIO_SUAVE : new Color(0xEEF3F5));
                g.fill(new RoundRectangle2D.Float(xs[i], 2, ws[i], 26, 26, 26));
                g.setColor(hover == i ? Tema.PRIMARIO : Tema.TEXTO_SUAVE);
                g.drawString(Tema.ajustar(opciones.get(i), fm, ws[i] - 18), xs[i] + 11, 2 + (26 - fm.getHeight()) / 2 + fm.getAscent());
            }
            g.dispose();
        }
    }
}
