import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Tabla de medicamentos con estilo moderno: filas altas, píldoras de estado, hover y estado vacío. */
public class TablaModerna extends JTable {
    private final ModeloInventario modelo;
    private int hoverFila = -1;
    private String vacioTitulo = "No hay medicamentos para mostrar";
    private String vacioTexto = "Agrega un medicamento para comenzar.";
    private Consumer<Medicamento> alActivar;
    private java.util.function.BiConsumer<Medicamento, Point> alContextual;

    public TablaModerna(ModeloInventario modelo) {
        super(modelo);
        this.modelo = modelo;
        setRowHeight(54);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setFillsViewportHeight(true);
        setBackground(Color.WHITE);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(true);
        setFocusable(true);
        setAutoResizeMode(AUTO_RESIZE_ALL_COLUMNS);
        setDefaultRenderer(Object.class, new Celda());
        setDefaultRenderer(Integer.class, new Celda());
        setDefaultRenderer(Double.class, new Celda());
        setDefaultRenderer(java.time.LocalDate.class, new Celda());
        setDefaultRenderer(Estado.class, new Celda());

        int[] anchos = {64, 230, 170, 100, 140, 140, 130, 110};
        for (int i = 0; i < anchos.length; i++) getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);

        JTableHeader cab = getTableHeader();
        cab.setReorderingAllowed(false);
        cab.setDefaultRenderer(new Cabecera());
        cab.setPreferredSize(new Dimension(0, 42));
        cab.setOpaque(true);
        cab.setBackground(new Color(0xF8FAFB));
        cab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int f = rowAtPoint(e.getPoint());
                if (f != hoverFila) { hoverFila = f; repaint(); }
            }
            @Override public void mouseExited(MouseEvent e) { hoverFila = -1; repaint(); }
            @Override public void mousePressed(MouseEvent e) { contextual(e); }
            @Override public void mouseReleased(MouseEvent e) { contextual(e); }
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && alActivar != null) {
                    Medicamento m = seleccionado();
                    if (m != null) alActivar.accept(m);
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "activar");
        getActionMap().put("activar", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                Medicamento m = seleccionado();
                if (m != null && alActivar != null) alActivar.accept(m);
            }
        });
    }

    private void contextual(MouseEvent e) {
        if (!e.isPopupTrigger() || alContextual == null) return;
        int f = rowAtPoint(e.getPoint());
        if (f < 0) return;
        setRowSelectionInterval(f, f);
        alContextual.accept(seleccionado(), e.getPoint());
    }

    public void alActivar(Consumer<Medicamento> c) { this.alActivar = c; }
    public void alContextual(java.util.function.BiConsumer<Medicamento, Point> c) { this.alContextual = c; }
    public void setVacio(String titulo, String texto) { vacioTitulo = titulo; vacioTexto = texto; repaint(); }
    public ModeloInventario modelo() { return modelo; }

    public Medicamento seleccionado() {
        int f = getSelectedRow();
        return f < 0 ? null : modelo.get(convertRowIndexToModel(f));
    }

    public void seleccionarId(int id) {
        for (int i = 0; i < getRowCount(); i++) {
            if (modelo.get(convertRowIndexToModel(i)).getId() == id) {
                setRowSelectionInterval(i, i);
                scrollRectToVisible(getCellRect(i, 0, true));
                return;
            }
        }
        clearSelection();
    }

    @Override public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
    }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (getRowCount() == 0) {
            Graphics2D g = Tema.calidad(g0);
            Rectangle r = getVisibleRect();
            int cx = r.x + r.width / 2, cy = r.y + Math.min(r.height / 2, 150);
            g.setColor(new Color(0xEEF4F5));
            g.fill(new Ellipse2D.Float(cx - 38, cy - 70, 76, 76));
            Iconos.de(Iconos.Tipo.VACIO, 36, Tema.PRIMARIO).paintIcon(this, g, cx - 18, cy - 50);
            g.setFont(Tema.negrita(15));
            g.setColor(Tema.TEXTO);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(vacioTitulo, cx - fm.stringWidth(vacioTitulo) / 2, cy + 32);
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO_SUAVE);
            fm = g.getFontMetrics();
            g.drawString(vacioTexto, cx - fm.stringWidth(vacioTexto) / 2, cy + 54);
            g.dispose();
        }
    }

    // ---- Cabecera ----
    private final class Cabecera extends JComponent implements TableCellRenderer {
        private String texto = "";
        private int columna;
        private int orden; // 1 asc, -1 desc, 0 ninguno

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int fila, int col) {
            texto = String.valueOf(v);
            columna = col;
            orden = 0;
            RowSorter<?> rs = t.getRowSorter();
            if (rs != null && !rs.getSortKeys().isEmpty()) {
                RowSorter.SortKey k = rs.getSortKeys().get(0);
                if (k.getColumn() == t.convertColumnIndexToModel(col) && k.getSortOrder() != SortOrder.UNSORTED)
                    orden = k.getSortOrder() == SortOrder.ASCENDING ? 1 : -1;
            }
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(0xF8FAFB));
            g.fillRect(0, 0, w, h);
            g.setColor(Tema.BORDE);
            g.fillRect(0, h - 1, w, 1);
            int mc = convertColumnIndexToModel(columna);
            boolean derecha = mc == 3;
            g.setFont(Tema.negrita(11));
            g.setColor(orden != 0 ? Tema.PRIMARIO : Tema.TEXTO_SUAVE);
            FontMetrics fm = g.getFontMetrics();
            String t = texto.toUpperCase();
            int tw = fm.stringWidth(t) + (orden != 0 ? 16 : 0);
            int x = derecha ? w - 16 - tw : (mc == 0 ? 20 : 16);
            g.drawString(t, x, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (orden != 0) {
                int ax = x + fm.stringWidth(t) + 8, ay = h / 2;
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int d = orden > 0 ? 1 : -1;
                g.drawLine(ax - 3, ay + d, ax, ay - d * 2);
                g.drawLine(ax, ay - d * 2, ax + 3, ay + d);
            }
            g.dispose();
        }
    }

    // ---- Celdas ----
    private final class Celda extends JComponent implements TableCellRenderer {
        private Medicamento m;
        private int col, fila;
        private boolean sel, hover;

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int fila, int col) {
            this.fila = fila;
            this.col = t.convertColumnIndexToModel(col);
            this.sel = s;
            this.hover = fila == hoverFila;
            this.m = modelo.get(t.convertRowIndexToModel(fila));
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(sel ? new Color(0xE9F6F3) : hover ? new Color(0xF5F9FA) : Color.WHITE);
            g.fillRect(0, 0, w, h);
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, h - 1, w, 1);
            if (sel && col == 0) {
                g.setColor(Tema.PRIMARIO);
                g.fill(new RoundRectangle2D.Float(0, 8, 4, h - 16, 4, 4));
            }
            Estado est = Estado.de(m);
            int cy = h / 2;
            switch (col) {
                case 0 -> {
                    g.setFont(Tema.negrita(12));
                    g.setColor(Tema.TEXTO_TENUE);
                    texto(g, String.format("#%03d", m.getId()), 20, cy);
                }
                case 1 -> {
                    g.setFont(Tema.negrita(14));
                    g.setColor(Tema.TEXTO);
                    FontMetrics fm = g.getFontMetrics();
                    texto(g, Tema.ajustar(m.getNombre(), fm, w - 24), 16, cy);
                }
                case 2 -> Pildora.dibujar(g, m.getCategoria(), 16, cy, Tema.normal(12), Tema.TEXTO_SUAVE, new Color(0xEDF2F4), false, w - 24);
                case 3 -> {
                    g.setFont(Tema.normal(13));
                    g.setColor(Tema.TEXTO);
                    String s = Tema.soles(m.getPrecio());
                    texto(g, s, w - 16 - g.getFontMetrics().stringWidth(s), cy);
                }
                case 4 -> {
                    if (m.getCantidad() == 0) {
                        Pildora.dibujar(g, "Agotado", 16, cy, Tema.negrita(12), Tema.PELIGRO, Tema.PELIGRO_SUAVE, false, w);
                    } else {
                        g.setFont(Tema.negrita(14));
                        g.setColor(Tema.TEXTO);
                        String s = String.valueOf(m.getCantidad());
                        texto(g, s, 16, cy);
                        int bx = 16 + g.getFontMetrics().stringWidth(s) + 10;
                        int bw = Math.max(0, Math.min(70, w - bx - 14));
                        if (bw > 14) {
                            g.setColor(new Color(0xE6EDF0));
                            g.fill(new RoundRectangle2D.Float(bx, cy - 3, bw, 6, 6, 6));
                            g.setColor(Tema.PRIMARIO);
                            g.fill(new RoundRectangle2D.Float(bx, cy - 3, Math.max(6, bw * (m.getCantidad() / (float) modelo.getMaxStock())), 6, 6, 6));
                        }
                    }
                }
                case 5 -> {
                    g.setFont(Tema.normal(13));
                    g.setColor(Tema.TEXTO);
                    texto(g, Tema.fecha(m.getFechaVencimiento()), 16, cy - 9);
                    g.setFont(Tema.negrita(11));
                    g.setColor(est == Estado.VIGENTE ? Tema.TEXTO_TENUE : est.color);
                    texto(g, Estado.relativo(m), 16, cy + 9);
                }
                case 6 -> Pildora.dibujar(g, est, 16, cy);
                default -> {
                    Color c = m.getUbicacion().endsWith("1") ? Tema.OK : m.getUbicacion().endsWith("2") ? Tema.AVISO : Tema.PELIGRO;
                    g.setColor(c);
                    g.fill(new Ellipse2D.Float(16, cy - 4, 8, 8));
                    g.setFont(Tema.normal(13));
                    g.setColor(Tema.TEXTO_SUAVE);
                    texto(g, m.getUbicacion(), 32, cy);
                }
            }
            g.dispose();
        }

        private void texto(Graphics2D g, String s, int x, int centroY) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(s, x, centroY - fm.getHeight() / 2 + fm.getAscent());
        }
    }
}
