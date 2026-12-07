import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Vista por almacenes: Almacén 1 (vigentes), 2 (por vencer) y 3 (vencidos). */
public class PaginaAlmacenes extends Pagina {
    private final Columna[] columnas = {
        new Columna("Almacén 1", "Vigentes · más de 30 días", Tema.OK, Tema.OK_SUAVE),
        new Columna("Almacén 2", "Vencen en 30 días o menos", Tema.AVISO, Tema.AVISO_SUAVE),
        new Columna("Almacén 3", "Medicamentos vencidos (no vendibles)", Tema.PELIGRO, Tema.PELIGRO_SUAVE)
    };

    public PaginaAlmacenes(Acciones app) {
        super(app);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 16, 24));
        add(encabezado("Almacenes", "La ubicación se asigna automáticamente según la fecha de vencimiento."), BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(1, 3, 0, 0));
        grid.setOpaque(false);
        for (Columna c : columnas) grid.add(c);
        add(grid, BorderLayout.CENTER);
    }

    @Override public void actualizar() {
        List<List<Medicamento>> grupos = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Medicamento m : app.controlador().getMedicamentos()) {
            int i = m.getUbicacion().endsWith("1") ? 0 : m.getUbicacion().endsWith("2") ? 1 : 2;
            grupos.get(i).add(m);
        }
        for (int i = 0; i < 3; i++) columnas[i].setDatos(grupos.get(i));
    }

    private final class Columna extends Tarjeta {
        private final String titulo, detalle;
        private final Color color, suave;
        private int productos, unidades;
        private double valor;
        private final Vertical lista = new Vertical();

        Columna(String titulo, String detalle, Color color, Color suave) {
            super(0);
            this.titulo = titulo;
            this.detalle = detalle;
            this.color = color;
            this.suave = suave;
            conAcento(color);
            setBorder(BorderFactory.createEmptyBorder(SOMBRA + 132, SOMBRA + 4, SOMBRA + 6, SOMBRA + 4));
            lista.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            JScrollPane sp = Scroll.de(lista);
            add(sp, BorderLayout.CENTER);
        }

        void setDatos(List<Medicamento> datos) {
            productos = datos.size();
            unidades = datos.stream().mapToInt(Medicamento::getCantidad).sum();
            valor = datos.stream().mapToDouble(m -> m.getPrecio() * m.getCantidad()).sum();
            lista.removeAll();
            List<Medicamento> orden = new ArrayList<>(datos);
            orden.sort(Comparator.comparing(Medicamento::getFechaVencimiento));
            if (orden.isEmpty()) {
                JLabel l = new JLabel("Sin medicamentos en este almacén", SwingConstants.CENTER);
                l.setFont(Tema.normal(13));
                l.setForeground(Tema.TEXTO_TENUE);
                l.setBorder(BorderFactory.createEmptyBorder(30, 0, 0, 0));
                l.setAlignmentX(0f);
                l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
                lista.add(l);
            }
            for (Medicamento m : orden) lista.add(new Item(m));
            lista.revalidate();
            lista.repaint();
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = Tema.calidad(g0);
            int s = SOMBRA, x = s + 20, y = s + 22, w = getWidth() - 2 * s;
            g.setColor(suave);
            g.fill(new RoundRectangle2D.Float(x, y, 44, 44, 14, 14));
            Iconos.de(Iconos.Tipo.ALMACEN, 24, color).paintIcon(this, g, x + 10, y + 10);
            g.setFont(Tema.negrita(17));
            g.setColor(Tema.TEXTO);
            g.drawString(titulo, x + 58, y + 19);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString(Tema.ajustar(detalle, g.getFontMetrics(), w - 98), x + 58, y + 37);
            // estadísticas
            int ey = y + 62, cw = (w - 40) / 3;
            String[] et = {"Productos", "Unidades", "Valor"};
            String[] va = {String.valueOf(productos), Tema.numero(unidades), Tema.soles(valor).replace("S/ ", "S/")};
            for (int i = 0; i < 3; i++) {
                int ex = x + i * cw;
                g.setFont(Tema.negrita(i == 2 ? 15 : 18));
                g.setColor(Tema.TEXTO);
                g.drawString(Tema.ajustar(va[i], g.getFontMetrics(), cw - 6), ex, ey + 18);
                g.setFont(Tema.normal(11));
                g.setColor(Tema.TEXTO_TENUE);
                g.drawString(et[i], ex, ey + 35);
            }
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(s + 1, s + 130, w - 2, 1);
            g.dispose();
        }
    }

    private final class Item extends JComponent {
        private final Medicamento m;
        private boolean hover;

        Item(Medicamento m) {
            this.m = m;
            setAlignmentX(0f);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Ver en inventario");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { app.verEnInventario(m.getNombre()); }
            });
        }

        @Override public Dimension getPreferredSize() { return new Dimension(100, 56); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 56); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            if (hover) {
                g.setColor(new Color(0xF3F7F8));
                g.fill(new RoundRectangle2D.Float(-6, 2, w + 12, h - 4, 12, 12));
            }
            Estado e = Estado.de(m);
            g.setColor(e.color);
            g.fill(new Ellipse2D.Float(0, h / 2f - 4, 8, 8));
            g.setFont(Tema.negrita(13));
            g.setColor(Tema.TEXTO);
            String u = m.getCantidad() + " uds";
            int uw = g.getFontMetrics().stringWidth(u);
            g.drawString(u, w - uw, h / 2 - 3);
            g.setFont(Tema.negrita(14));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(Tema.ajustar(m.getNombre(), fm, w - 28 - uw - 8), 20, h / 2 - 3);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString(Tema.ajustar(Tema.fecha(m.getFechaVencimiento()) + " · " + Estado.relativo(m), g.getFontMetrics(), w - 28), 20, h / 2 + 14);
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, h - 1, w, 1);
            g.dispose();
        }
    }
}
