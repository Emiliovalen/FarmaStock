import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.function.Consumer;

/** Selector de fecha moderno: campo con calendario desplegable. */
public class SelectorFecha extends JComponent {
    private LocalDate fecha;
    private boolean enfocado;
    private final JPopupMenu popup = new JPopupMenu();
    private final Calendario calendario;

    public SelectorFecha(LocalDate inicial) {
        this.fecha = inicial;
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        calendario = new Calendario(inicial, f -> { setFecha(f); popup.setVisible(false); });
        popup.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        popup.setBackground(Color.WHITE);
        popup.add(calendario);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); alternar(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { enfocado = true; repaint(); }
            @Override public void focusLost(FocusEvent e) { enfocado = false; repaint(); }
        });
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_SPACE || e.getKeyCode() == KeyEvent.VK_DOWN) { alternar(); e.consume(); }
            }
        });
    }

    private void alternar() {
        if (popup.isVisible()) { popup.setVisible(false); return; }
        calendario.mostrar(fecha);
        popup.show(this, 0, getHeight() + 4);
    }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate f) { fecha = f; repaint(); }

    @Override public Dimension getPreferredSize() { return new Dimension(180, 42); }
    @Override public Dimension getMinimumSize() { return new Dimension(60, 42); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 42); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        boolean activo = enfocado || popup.isVisible();
        g.setColor(activo ? Color.WHITE : new Color(0xF7F9FA));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 11, 11));
        if (activo) {
            g.setColor(Tema.alfa(Tema.PRIMARIO, 40));
            g.setStroke(new BasicStroke(4f));
            g.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 11, 11));
        }
        g.setColor(activo ? Tema.PRIMARIO : Tema.BORDE);
        g.setStroke(new BasicStroke(activo ? 1.5f : 1f));
        g.draw(new RoundRectangle2D.Float(.75f, .75f, w - 1.5f, h - 1.5f, 11, 11));
        Iconos.de(Iconos.Tipo.CALENDARIO, 18, activo ? Tema.PRIMARIO : Tema.TEXTO_TENUE).paintIcon(this, g, 14, (h - 18) / 2);
        g.setFont(Tema.normal(14));
        g.setColor(Tema.TEXTO);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(fecha == null ? "Seleccionar" : Tema.fecha(fecha), 42, (h - fm.getHeight()) / 2 + fm.getAscent());
        Iconos.de(Iconos.Tipo.FLECHA_ABAJO, 14, Tema.TEXTO_TENUE).paintIcon(this, g, w - 28, (h - 14) / 2);
        g.dispose();
    }

    /** Calendario mensual dibujado a mano. */
    static final class Calendario extends JComponent {
        private static final int CELDA = 38, MARGEN = 14, CAB = 56, SEM = 28, PIE = 48;
        private YearMonth mes;
        private LocalDate seleccion;
        private int hoverDia = -1;
        private final Consumer<LocalDate> alElegir;
        private final String[] SEMANA = {"L", "M", "M", "J", "V", "S", "D"};

        Calendario(LocalDate inicial, Consumer<LocalDate> alElegir) {
            this.alElegir = alElegir;
            mostrar(inicial);
            setOpaque(true);
            setBackground(Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { hoverDia = celda(e.getX(), e.getY()); repaint(); }
                @Override public void mouseExited(MouseEvent e) { hoverDia = -1; repaint(); }
                @Override public void mousePressed(MouseEvent e) { clic(e.getX(), e.getY()); }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
        }

        void mostrar(LocalDate f) {
            seleccion = f;
            mes = YearMonth.from(f == null ? LocalDate.now() : f);
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(CELDA * 7 + MARGEN * 2, CAB + SEM + CELDA * 6 + PIE);
        }

        private int celda(int x, int y) {
            int gy = y - CAB - SEM;
            int gx = x - MARGEN;
            if (gy < 0 || gx < 0 || gx >= CELDA * 7 || gy >= CELDA * 6) return -1;
            return (gy / CELDA) * 7 + gx / CELDA;
        }

        private LocalDate fechaDe(int idx) {
            int offset = mes.atDay(1).getDayOfWeek().getValue() - 1;
            return mes.atDay(1).plusDays(idx - offset);
        }

        private void clic(int x, int y) {
            int w = getWidth();
            if (y < CAB) {
                if (x < 44) mes = mes.minusYears(1);
                else if (x < 88) mes = mes.minusMonths(1);
                else if (x > w - 44) mes = mes.plusYears(1);
                else if (x > w - 88) mes = mes.plusMonths(1);
                repaint();
                return;
            }
            int idx = celda(x, y);
            if (idx >= 0) { alElegir.accept(fechaDe(idx)); return; }
            if (y > CAB + SEM + CELDA * 6) {
                if (x < w / 2) alElegir.accept(LocalDate.now());
                else alElegir.accept(LocalDate.now().plusYears(1));
            }
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, w, getHeight());
            // Cabecera
            g.setFont(Tema.negrita(15));
            g.setColor(Tema.TEXTO);
            String t = Character.toUpperCase(Tema.mesLargo(mes.getMonthValue()).charAt(0)) + Tema.mesLargo(mes.getMonthValue()).substring(1) + " " + mes.getYear();
            FontMetrics fm = g.getFontMetrics();
            g.drawString(t, (w - fm.stringWidth(t)) / 2, 34);
            Color flecha = Tema.TEXTO_SUAVE;
            Iconos.de(Iconos.Tipo.FLECHA_IZQ, 16, Tema.TEXTO_TENUE).paintIcon(this, g, 10, 18);
            Iconos.de(Iconos.Tipo.FLECHA_IZQ, 16, flecha).paintIcon(this, g, 24, 18);
            Iconos.de(Iconos.Tipo.FLECHA_DER, 16, flecha).paintIcon(this, g, w - 40, 18);
            Iconos.de(Iconos.Tipo.FLECHA_DER, 16, Tema.TEXTO_TENUE).paintIcon(this, g, w - 26, 18);
            // Días de la semana
            g.setFont(Tema.negrita(11));
            g.setColor(Tema.TEXTO_TENUE);
            fm = g.getFontMetrics();
            for (int i = 0; i < 7; i++) {
                int cx = MARGEN + i * CELDA + CELDA / 2;
                g.drawString(SEMANA[i], cx - fm.stringWidth(SEMANA[i]) / 2, CAB + 16);
            }
            // Días
            LocalDate hoy = LocalDate.now();
            g.setFont(Tema.normal(13));
            fm = g.getFontMetrics();
            for (int idx = 0; idx < 42; idx++) {
                LocalDate d = fechaDe(idx);
                int cx = MARGEN + (idx % 7) * CELDA + CELDA / 2;
                int cy = CAB + SEM + (idx / 7) * CELDA + CELDA / 2;
                boolean delMes = YearMonth.from(d).equals(mes);
                boolean sel = d.equals(seleccion);
                boolean esHoy = d.equals(hoy);
                if (sel) {
                    g.setColor(Tema.PRIMARIO);
                    g.fill(new Ellipse2D.Float(cx - 16, cy - 16, 32, 32));
                } else if (idx == hoverDia) {
                    g.setColor(new Color(0xE8F1F2));
                    g.fill(new Ellipse2D.Float(cx - 16, cy - 16, 32, 32));
                } else if (esHoy) {
                    g.setColor(Tema.PRIMARIO);
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(new Ellipse2D.Float(cx - 15.5f, cy - 15.5f, 31, 31));
                }
                g.setFont(sel || esHoy ? Tema.negrita(13) : Tema.normal(13));
                g.setColor(sel ? Color.WHITE : delMes ? Tema.TEXTO : new Color(0xB9C5CA));
                String s = String.valueOf(d.getDayOfMonth());
                fm = g.getFontMetrics();
                g.drawString(s, cx - fm.stringWidth(s) / 2, cy + (fm.getAscent() - fm.getDescent()) / 2);
            }
            // Pie
            int py = CAB + SEM + CELDA * 6;
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, py, w, 1);
            g.setFont(Tema.negrita(12));
            g.setColor(Tema.PRIMARIO);
            fm = g.getFontMetrics();
            String a = "Hoy", b = "En 1 año";
            int ty = py + (PIE - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(a, w / 4 - fm.stringWidth(a) / 2, ty);
            g.drawString(b, 3 * w / 4 - fm.stringWidth(b) / 2, ty);
            g.dispose();
        }
    }
}
