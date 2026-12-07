import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/** Reportes: gráficos, agrupación por categoría y próximos a vencer. */
public class PaginaReportes extends Pagina {
    private final Segmentado vistas = new Segmentado("Gráficos", "Por categoría", "Próximos a vencer");
    private final CardLayout cartas = new CardLayout();
    private final JPanel contenido = new JPanel(cartas);

    // Gráficos
    private final GraficoBarras barras = new GraficoBarras();
    private final GraficoDona dona = new GraficoDona();
    private final GraficoBarrasH valores = new GraficoBarrasH();
    // Por categoría
    private final JPanel rejilla = new JPanel(new GridLayout(0, 2, 0, 0));
    // Próximos a vencer
    private final ModeloInventario modeloVencer = new ModeloInventario();
    private final TablaModerna tablaVencer = new TablaModerna(modeloVencer);
    private final Contador dias = new Contador(1, 3650, Estado.DIAS_ALERTA);
    private final Segmentado rapidos = new Segmentado("7 días", "15 días", "30 días", "60 días", "90 días");
    private final Resumen resumen = new Resumen();
    private static final int[] RAPIDOS = {7, 15, 30, 60, 90};

    public PaginaReportes(Acciones app) {
        super(app);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 16, 24));
        add(encabezado("Reportes", "Analiza el estado de tu inventario.", vistas), BorderLayout.NORTH);

        contenido.setOpaque(false);
        contenido.add(construirGraficos(), "0");
        contenido.add(construirCategorias(), "1");
        contenido.add(construirVencer(), "2");
        add(contenido, BorderLayout.CENTER);

        vistas.alCambiar(i -> { cartas.show(contenido, String.valueOf(i)); alMostrar(); });
    }

    private JComponent construirGraficos() {
        Vertical v = new Vertical();
        v.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        Tarjeta a = new Tarjeta(20);
        a.add(Tarjeta.titulo("Stock por categoría", "Unidades disponibles en cada categoría"), BorderLayout.NORTH);
        a.add(barras, BorderLayout.CENTER);
        Tarjeta b = new Tarjeta(20);
        b.add(Tarjeta.titulo("Estado del inventario", "Según la fecha de vencimiento"), BorderLayout.NORTH);
        b.add(dona, BorderLayout.CENTER);
        JPanel f1 = fila(a, 3, b, 2);
        f1.setPreferredSize(new Dimension(100, 320));
        f1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
        v.add(f1);
        Tarjeta c = new Tarjeta(20);
        c.add(Tarjeta.titulo("Valor del inventario por categoría", "Precio × cantidad en stock"), BorderLayout.NORTH);
        c.add(valores, BorderLayout.CENTER);
        c.setAlignmentX(0f);
        v.add(c);
        return Scroll.de(v);
    }

    private JComponent construirCategorias() {
        rejilla.setOpaque(false);
        Vertical v = new Vertical();
        v.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        rejilla.setAlignmentX(0f);
        v.add(rejilla);
        return Scroll.de(v);
    }

    private JComponent construirVencer() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setOpaque(false);
        Tarjeta control = new Tarjeta(0);
        control.setBorder(BorderFactory.createEmptyBorder(Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA));
        JPanel fila = new JPanel(null) {
            @Override public void doLayout() {
                int w = getWidth();
                dias.setBounds(w - 16 - 150, 16, 150, 42);
                Dimension d = rapidos.getPreferredSize();
                rapidos.setBounds(w - 16 - 150 - 12 - d.width, 16, d.width, 42);
            }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Tema.calidad(g0);
                g.setFont(Tema.negrita(15));
                g.setColor(Tema.TEXTO);
                g.drawString("Próximos a vencer", 20, 32);
                g.setFont(Tema.normal(12));
                g.setColor(Tema.TEXTO_TENUE);
                g.drawString("Medicamentos que vencen dentro del plazo indicado", 20, 50);
                g.dispose();
            }
        };
        fila.setOpaque(false);
        fila.setPreferredSize(new Dimension(100, 74));
        fila.add(rapidos);
        fila.add(dias);
        control.add(fila, BorderLayout.CENTER);

        dias.alCambiar(n -> { sincronizarRapidos(n); recalcularVencer(); });
        rapidos.seleccionar(2, false);
        rapidos.alCambiar(i -> { dias.fijar(RAPIDOS[i], false); recalcularVencer(); });

        Tarjeta tarjeta = new Tarjeta(0);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA));
        JPanel interior = new JPanel(new BorderLayout());
        interior.setOpaque(false);
        JScrollPane sp = new JScrollPane(tablaVencer);
        Scroll.estilizar(sp);
        sp.setColumnHeaderView(tablaVencer.getTableHeader());
        sp.getViewport().setBackground(Color.WHITE);
        sp.getViewport().setOpaque(true);
        interior.add(resumen, BorderLayout.NORTH);
        interior.add(sp, BorderLayout.CENTER);
        tarjeta.add(interior, BorderLayout.CENTER);
        tablaVencer.alActivar(m -> app.verEnInventario(m.getNombre()));
        tablaVencer.setVacio("Nada por vencer en este plazo", "Ningún medicamento vence dentro del plazo indicado.");

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.add(control, BorderLayout.CENTER);
        p.add(arriba, BorderLayout.NORTH);
        p.add(tarjeta, BorderLayout.CENTER);
        return p;
    }

    private void sincronizarRapidos(int n) {
        for (int i = 0; i < RAPIDOS.length; i++) if (RAPIDOS[i] == n) { rapidos.seleccionar(i, false); return; }
    }

    private void recalcularVencer() {
        List<Medicamento> lista = new ArrayList<>(app.controlador().obtenerProximosAVencer(dias.getValor()));
        lista.sort(Comparator.comparing(Medicamento::getFechaVencimiento));
        modeloVencer.setDatos(lista);
        resumen.setDatos(lista, dias.getValor());
    }

    @Override public void alMostrar() {
        int i = vistas.getSeleccion();
        if (i == 0) { barras.reiniciar(); }
    }

    @Override public void actualizar() {
        List<Medicamento> todos = app.controlador().getMedicamentos();
        int vencidos = 0, porVencer = 0, vigentes = 0;
        Map<String, Integer> unidades = new TreeMap<>();
        Map<String, Double> valor = new TreeMap<>();
        for (Medicamento m : todos) {
            switch (Estado.de(m)) {
                case VENCIDO -> vencidos++;
                case POR_VENCER -> porVencer++;
                default -> vigentes++;
            }
            unidades.merge(m.getCategoria(), m.getCantidad(), Integer::sum);
            valor.merge(m.getCategoria(), m.getPrecio() * m.getCantidad(), Double::sum);
        }
        barras.setDatos(unidades.entrySet().stream().map(e -> new GraficoBarras.Dato(e.getKey(), e.getValue())).collect(Collectors.toList()), Tema.INFO, "unidades");
        dona.setDatos(List.of(
                new GraficoDona.Segmento("Vigentes", vigentes, Tema.OK),
                new GraficoDona.Segmento("Por vencer", porVencer, Tema.AVISO),
                new GraficoDona.Segmento("Vencidos", vencidos, Tema.PELIGRO)), String.valueOf(todos.size()), "medicamentos");
        List<Map.Entry<String, Double>> orden = new ArrayList<>(valor.entrySet());
        orden.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<GraficoBarrasH.Fila> filas = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Double> e : orden) filas.add(new GraficoBarrasH.Fila(e.getKey(), e.getValue(), Tema.soles(e.getValue()), Tema.SERIE[i++ % Tema.SERIE.length]));
        valores.setFilas(filas);

        // Por categoría
        rejilla.removeAll();
        Map<String, ArrayList<Medicamento>> grupos = app.controlador().agruparPorCategoria();
        int k = 0;
        for (String cat : new TreeSet<>(grupos.keySet())) rejilla.add(new TarjetaCategoria(cat, grupos.get(cat), Tema.SERIE[k++ % Tema.SERIE.length]));
        if (grupos.size() % 2 == 1) { JPanel vacio = new JPanel(); vacio.setOpaque(false); rejilla.add(vacio); }
        if (grupos.isEmpty()) {
            JLabel l = new JLabel("No hay medicamentos registrados", SwingConstants.CENTER);
            l.setFont(Tema.normal(14));
            l.setForeground(Tema.TEXTO_TENUE);
            rejilla.setLayout(new BorderLayout());
            rejilla.add(l, BorderLayout.CENTER);
        } else if (!(rejilla.getLayout() instanceof GridLayout)) {
            rejilla.setLayout(new GridLayout(0, 2, 0, 0));
        }
        rejilla.revalidate();
        rejilla.repaint();
        recalcularVencer();
    }

    // ---- Resumen de próximos a vencer ----
    private static final class Resumen extends JComponent {
        private int n, unidades, plazo;
        private double valor;

        Resumen() { setPreferredSize(new Dimension(100, 50)); }

        void setDatos(List<Medicamento> l, int plazo) {
            n = l.size();
            this.plazo = plazo;
            unidades = l.stream().mapToInt(Medicamento::getCantidad).sum();
            valor = l.stream().mapToDouble(m -> m.getPrecio() * m.getCantidad()).sum();
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, h - 1, w, 1);
            g.setFont(Tema.negrita(13));
            g.setColor(n == 0 ? Tema.OK : Tema.AVISO);
            FontMetrics fm = g.getFontMetrics();
            String a = n + (n == 1 ? " medicamento" : " medicamentos") + " en los próximos " + plazo + " días";
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(a, 20, ty);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            String b = Tema.numero(unidades) + " unidades  ·  " + Tema.soles(valor) + " en riesgo";
            g.drawString(b, w - 20 - g.getFontMetrics().stringWidth(b), ty);
            g.dispose();
        }
    }

    // ---- Tarjeta por categoría ----
    private final class TarjetaCategoria extends Tarjeta {
        private final String nombre;
        private final int unidades;
        private final double valor;
        private final Color color;

        TarjetaCategoria(String nombre, List<Medicamento> lista, Color color) {
            super(0);
            this.nombre = nombre;
            this.color = color;
            this.unidades = lista.stream().mapToInt(Medicamento::getCantidad).sum();
            this.valor = lista.stream().mapToDouble(m -> m.getPrecio() * m.getCantidad()).sum();
            setBorder(BorderFactory.createEmptyBorder(SOMBRA + 74, SOMBRA + 20, SOMBRA + 14, SOMBRA + 20));
            JPanel filas = new JPanel();
            filas.setOpaque(false);
            filas.setLayout(new BoxLayout(filas, BoxLayout.Y_AXIS));
            List<Medicamento> orden = new ArrayList<>(lista);
            orden.sort(Comparator.comparing(Medicamento::getNombre, String.CASE_INSENSITIVE_ORDER));
            for (Medicamento m : orden) filas.add(new FilaMini(m));
            add(filas, BorderLayout.CENTER);
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = Tema.calidad(g0);
            int s = SOMBRA, x = s + 20, y = s + 20, w = getWidth() - 2 * s;
            g.setColor(Tema.alfa(color, 28));
            g.fill(new RoundRectangle2D.Float(x, y, 38, 38, 12, 12));
            Iconos.de(Iconos.Tipo.CATEGORIA, 19, color).paintIcon(this, g, x + 9, y + 9);
            g.setFont(Tema.negrita(15));
            g.setColor(Tema.TEXTO);
            String contador = getComponentCount() > 0 ? "" : "";
            g.drawString(Tema.ajustar(nombre, g.getFontMetrics(), w - 40 - 60 - 120), x + 50, y + 16);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString(Tema.numero(unidades) + " unidades  ·  " + Tema.soles(valor), x + 50, y + 33);
            g.dispose();
        }
    }

    private final class FilaMini extends JComponent {
        private final Medicamento m;
        private boolean hover;

        FilaMini(Medicamento m) {
            this.m = m;
            setAlignmentX(0f);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { app.verEnInventario(m.getNombre()); }
            });
        }

        @Override public Dimension getPreferredSize() { return new Dimension(100, 38); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 38); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            if (hover) {
                g.setColor(new Color(0xF3F7F8));
                g.fill(new RoundRectangle2D.Float(-6, 1, w + 12, h - 2, 10, 10));
            }
            Estado e = Estado.de(m);
            g.setColor(e.color);
            g.fill(new Ellipse2D.Float(0, h / 2f - 3.5f, 7, 7));
            g.setFont(Tema.negrita(13));
            g.setColor(Tema.TEXTO);
            String u = m.getCantidad() + " uds";
            int uw = g.getFontMetrics().stringWidth(u);
            g.drawString(u, w - uw, (h - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
            g.setFont(Tema.normal(13));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(Tema.ajustar(m.getNombre(), fm, w - 20 - uw - 8), 18, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, h - 1, w, 1);
            g.dispose();
        }
    }
}
