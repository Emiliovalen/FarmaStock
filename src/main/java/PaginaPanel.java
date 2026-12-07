import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/** Panel principal: indicadores, gráficos y lista de medicamentos que requieren atención. */
public class PaginaPanel extends Pagina {
    private final Kpi kpiMedicamentos = new Kpi("Medicamentos", Iconos.Tipo.PASTILLA, Tema.PRIMARIO, Tema.PRIMARIO_SUAVE);
    private final Kpi kpiUnidades = new Kpi("Unidades en stock", Iconos.Tipo.CAPAS, Tema.INFO, Tema.INFO_SUAVE);
    private final Kpi kpiValor = new Kpi("Valor del inventario", Iconos.Tipo.BILLETE, Tema.VIOLETA, Tema.VIOLETA_SUAVE);
    private final Kpi kpiAlertas = new Kpi("Alertas de vencimiento", Iconos.Tipo.ALERTA, Tema.AVISO, Tema.AVISO_SUAVE);
    private final GraficoBarras barras = new GraficoBarras();
    private final GraficoDona dona = new GraficoDona();
    private final ListaAtencion lista = new ListaAtencion();
    private final ResumenAlmacenes almacenes = new ResumenAlmacenes();
    private final JLabel saludo = new JLabel();
    private final JLabel fecha = new JLabel();

    public PaginaPanel(Acciones app) {
        super(app);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 8, 24));

        Boton registrar = new Boton("Registrar medicamento", Iconos.Tipo.AGREGAR, Boton.Estilo.PRIMARIO);
        registrar.addActionListener(e -> app.agregar());
        JComponent enc = encabezado("", "", registrar);
        // Reemplazamos los textos del encabezado por etiquetas dinámicas (saludo y fecha)
        JPanel textos = (JPanel) ((BorderLayout) enc.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        textos.removeAll();
        saludo.setText("Buenos días, Administrador");
        fecha.setText("Miércoles, 30 de septiembre de 2026  ·  Resumen de tu inventario");
        saludo.setFont(Tema.negrita(26));
        saludo.setForeground(Tema.TEXTO);
        saludo.setAlignmentX(0f);
        fecha.setFont(Tema.normal(14));
        fecha.setForeground(Tema.TEXTO_SUAVE);
        fecha.setAlignmentX(0f);
        textos.add(saludo);
        textos.add(Box.createVerticalStrut(4));
        textos.add(fecha);

        Vertical contenido = new Vertical();
        contenido.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        enc.setAlignmentX(0f);
        enc.setMaximumSize(new Dimension(Integer.MAX_VALUE, enc.getPreferredSize().height));
        contenido.add(enc);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 0, 0));
        kpis.setOpaque(false);
        kpiValor.setFormato(Tema::soles);
        kpis.add(kpiMedicamentos);
        kpis.add(kpiUnidades);
        kpis.add(kpiValor);
        kpis.add(kpiAlertas);
        kpis.setAlignmentX(0f);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 138));
        contenido.add(kpis);

        Tarjeta cBarras = new Tarjeta(20);
        cBarras.add(Tarjeta.titulo("Stock por categoría", "Unidades disponibles en cada categoría"), BorderLayout.NORTH);
        cBarras.add(barras, BorderLayout.CENTER);
        Tarjeta cDona = new Tarjeta(20);
        cDona.add(Tarjeta.titulo("Estado del inventario", "Según la fecha de vencimiento"), BorderLayout.NORTH);
        cDona.add(dona, BorderLayout.CENTER);
        JPanel fila2 = fila(cBarras, 3, cDona, 2);
        fila2.setPreferredSize(new Dimension(100, 300));
        fila2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        contenido.add(fila2);

        Tarjeta cLista = new Tarjeta(20);
        cLista.add(Tarjeta.titulo("Requieren atención", "Productos vencidos o próximos a vencer"), BorderLayout.NORTH);
        cLista.add(lista, BorderLayout.CENTER);
        Tarjeta cAlm = new Tarjeta(20);
        cAlm.add(Tarjeta.titulo("Almacenes", "Asignación automática según vencimiento"), BorderLayout.NORTH);
        cAlm.add(almacenes, BorderLayout.CENTER);
        JPanel fila3 = fila(cLista, 3, cAlm, 2);
        fila3.setPreferredSize(new Dimension(100, 340));
        fila3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        contenido.add(fila3);

        JScrollPane sp = Scroll.de(contenido);
        add(sp, BorderLayout.CENTER);
    }

    @Override public void alMostrar() {
        kpiMedicamentos.reiniciar();
        kpiUnidades.reiniciar();
        kpiValor.reiniciar();
        kpiAlertas.reiniciar();
        barras.reiniciar();
        actualizar();
    }

    @Override public void actualizar() {
        List<Medicamento> todos = app.controlador().getMedicamentos();
        int hora = java.time.LocalTime.now().getHour();
        saludo.setText((hora < 12 ? "Buenos días" : hora < 19 ? "Buenas tardes" : "Buenas noches") + ", Administrador");
        String f = Tema.fechaLarga(LocalDate.now());
        fecha.setText(Character.toUpperCase(f.charAt(0)) + f.substring(1) + "  ·  Resumen de tu inventario");

        int unidades = 0, vencidos = 0, porVencer = 0, vigentes = 0;
        double valor = 0, enRiesgo = 0;
        for (Medicamento m : todos) {
            unidades += m.getCantidad();
            double v = m.getPrecio() * m.getCantidad();
            valor += v;
            switch (Estado.de(m)) {
                case VENCIDO -> { vencidos++; enRiesgo += v; }
                case POR_VENCER -> { porVencer++; enRiesgo += v; }
                default -> vigentes++;
            }
        }
        kpiMedicamentos.setValor(todos.size(), "Referencias distintas", null);
        kpiUnidades.setValor(unidades, "Unidades disponibles en total", null);
        kpiValor.setValor(valor, enRiesgo > 0 ? Tema.soles(enRiesgo) + " en riesgo" : "Sin productos en riesgo",
                enRiesgo > 0 ? Tema.AVISO : Tema.OK);
        int alertas = vencidos + porVencer;
        kpiAlertas.setValor(alertas, alertas == 0 ? "Todo en orden" : vencidos + " vencidos · " + porVencer + " por vencer",
                alertas == 0 ? Tema.OK : Tema.PELIGRO);

        Map<String, Integer> porCat = new TreeMap<>();
        for (Medicamento m : todos) porCat.merge(m.getCategoria(), m.getCantidad(), Integer::sum);
        barras.setDatos(porCat.entrySet().stream().map(e -> new GraficoBarras.Dato(e.getKey(), e.getValue())).collect(Collectors.toList()),
                Tema.PRIMARIO, "unidades");

        dona.setDatos(List.of(
                new GraficoDona.Segmento("Vigentes", vigentes, Tema.OK),
                new GraficoDona.Segmento("Por vencer", porVencer, Tema.AVISO),
                new GraficoDona.Segmento("Vencidos", vencidos, Tema.PELIGRO)),
                String.valueOf(todos.size()), "medicamentos");

        lista.setDatos(todos);
        almacenes.setDatos(todos);
    }

    // ---- Lista de atención ----
    private final class ListaAtencion extends JPanel {
        ListaAtencion() {
            super(null);
            setOpaque(false);
        }

        void setDatos(List<Medicamento> todos) {
            removeAll();
            List<Medicamento> riesgo = todos.stream().filter(m -> Estado.de(m) != Estado.VIGENTE)
                    .sorted(Comparator.comparingLong(Estado::dias)).limit(5).collect(Collectors.toList());
            if (riesgo.isEmpty()) {
                add(new Vacio());
            } else {
                for (Medicamento m : riesgo) add(new Fila(m));
            }
            revalidate();
            repaint();
        }

        @Override public void doLayout() {
            int y = 0;
            for (Component c : getComponents()) {
                int h = c instanceof Vacio ? getHeight() : 52;
                c.setBounds(0, y, getWidth(), h);
                y += h;
            }
        }

        @Override public Dimension getPreferredSize() { return new Dimension(300, 52 * 5); }
    }

    private final class Fila extends JComponent {
        private final Medicamento m;
        private boolean hover;

        Fila(Medicamento m) {
            this.m = m;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Ver en inventario");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { app.verEnInventario(m.getNombre()); }
            });
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            Estado e = Estado.de(m);
            if (hover) {
                g.setColor(new Color(0xF3F7F8));
                g.fill(new RoundRectangle2D.Float(-6, 2, w + 12, h - 4, 12, 12));
            }
            g.setColor(e.suave);
            g.fill(new Ellipse2D.Float(0, (h - 36) / 2f, 36, 36));
            Iconos.de(e == Estado.VENCIDO ? Iconos.Tipo.ALERTA : Iconos.Tipo.RELOJ, 18, e.color).paintIcon(this, g, 9, (h - 18) / 2);
            // texto de la derecha
            String der = Estado.relativo(m);
            g.setFont(Tema.negrita(12));
            FontMetrics fr = g.getFontMetrics();
            int pw = fr.stringWidth(der) + 22;
            Pildora.dibujar(g, der, w - pw, h / 2, Tema.negrita(12), e.color, e.suave, false, pw + 4);
            g.setFont(Tema.negrita(14));
            g.setColor(Tema.TEXTO);
            FontMetrics fm = g.getFontMetrics();
            int tx = 50, maxW = w - tx - pw - 14;
            g.drawString(Tema.ajustar(m.getNombre(), fm, maxW), tx, h / 2 - 3);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString(Tema.ajustar(m.getCantidad() + " unidades · " + m.getCategoria() + " · " + Tema.fecha(m.getFechaVencimiento()),
                    g.getFontMetrics(), maxW), tx, h / 2 + 14);
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, h - 1, w, 1);
            g.dispose();
        }
    }

    private static final class Vacio extends JComponent {
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int cx = getWidth() / 2, cy = getHeight() / 2 - 12;
            g.setColor(Tema.OK_SUAVE);
            g.fill(new Ellipse2D.Float(cx - 30, cy - 38, 60, 60));
            Iconos.de(Iconos.Tipo.CHECK, 28, Tema.OK).paintIcon(this, g, cx - 14, cy - 22);
            g.setFont(Tema.negrita(15));
            g.setColor(Tema.TEXTO);
            FontMetrics fm = g.getFontMetrics();
            String a = "Todo en orden";
            g.drawString(a, cx - fm.stringWidth(a) / 2, cy + 44);
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO_SUAVE);
            fm = g.getFontMetrics();
            String b = "No hay medicamentos vencidos ni por vencer.";
            g.drawString(b, cx - fm.stringWidth(b) / 2, cy + 66);
            g.dispose();
        }
    }

    // ---- Resumen de almacenes ----
    private static final class ResumenAlmacenes extends JComponent {
        private final int[] productos = new int[3];
        private final int[] unidades = new int[3];
        private int total;
        private float progreso = 1f;
        private final javax.swing.Timer anim = new javax.swing.Timer(16, null);
        private long t0;

        ResumenAlmacenes() {
            setOpaque(false);
            anim.addActionListener(e -> {
                float t = (System.currentTimeMillis() - t0) / 700f;
                if (t >= 1f) { t = 1f; anim.stop(); }
                progreso = 1f - (float) Math.pow(1 - t, 3);
                repaint();
            });
        }

        void setDatos(List<Medicamento> todos) {
            Arrays.fill(productos, 0);
            Arrays.fill(unidades, 0);
            for (Medicamento m : todos) {
                int i = m.getUbicacion().endsWith("1") ? 0 : m.getUbicacion().endsWith("2") ? 1 : 2;
                productos[i]++;
                unidades[i] += m.getCantidad();
            }
            total = todos.size();
            progreso = 0;
            t0 = System.currentTimeMillis();
            anim.start();
            repaint();
        }

        @Override public void removeNotify() { anim.stop(); super.removeNotify(); }
        @Override public Dimension getPreferredSize() { return new Dimension(260, 230); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            String[] nombres = {"Almacén 1", "Almacén 2", "Almacén 3"};
            String[] desc = {"Vigentes · más de 30 días", "Vencen en 30 días o menos", "Medicamentos vencidos"};
            Color[] col = {Tema.OK, Tema.AVISO, Tema.PELIGRO};
            Color[] sua = {Tema.OK_SUAVE, Tema.AVISO_SUAVE, Tema.PELIGRO_SUAVE};
            int w = getWidth();
            int fh = Math.min(76, getHeight() / 3);
            for (int i = 0; i < 3; i++) {
                int y = i * fh + 4;
                g.setColor(sua[i]);
                g.fill(new RoundRectangle2D.Float(0, y + 2, 40, 40, 12, 12));
                Iconos.de(Iconos.Tipo.ALMACEN, 20, col[i]).paintIcon(this, g, 10, y + 12);
                g.setFont(Tema.negrita(14));
                g.setColor(Tema.TEXTO);
                g.drawString(nombres[i], 54, y + 17);
                g.setFont(Tema.normal(12));
                g.setColor(Tema.TEXTO_SUAVE);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(Tema.ajustar(desc[i], fm, w - 54 - 70), 54, y + 34);
                g.setFont(Tema.negrita(18));
                g.setColor(Tema.TEXTO);
                String n = String.valueOf(productos[i]);
                g.drawString(n, w - g.getFontMetrics().stringWidth(n), y + 20);
                g.setFont(Tema.normal(11));
                g.setColor(Tema.TEXTO_TENUE);
                String u = unidades[i] + " uds";
                g.drawString(u, w - g.getFontMetrics().stringWidth(u), y + 35);
                g.setColor(new Color(0xEDF2F4));
                g.fill(new RoundRectangle2D.Float(54, y + 44, w - 54, 6, 6, 6));
                if (total > 0 && productos[i] > 0) {
                    g.setColor(col[i]);
                    g.fill(new RoundRectangle2D.Float(54, y + 44, Math.max(6, (w - 54) * productos[i] / (float) total * progreso), 6, 6, 6));
                }
            }
            g.dispose();
        }
    }
}
