import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Menú lateral de navegación con marca, secciones, usuario y acciones de sesión. */
public class BarraLateral extends JPanel {
    public static final int ANCHO = 248;

    private final Item[] items;
    private final Boton btnGuardar = new Boton("Guardar respaldo", Iconos.Tipo.GUARDAR, Boton.Estilo.LATERAL);
    private final Boton btnSalir = new Boton("", Iconos.Tipo.SALIR, Boton.Estilo.LATERAL);
    private int seleccion;
    private int alertas;
    private Consumer<String> alElegir = s -> { };

    public BarraLateral(Runnable guardar, Runnable cerrarSesion) {
        super(null);
        setOpaque(true);
        setPreferredSize(new Dimension(ANCHO, 100));
        items = new Item[]{
            new Item("Panel principal", Iconos.Tipo.INICIO, "inicio"),
            new Item("Inventario", Iconos.Tipo.INVENTARIO, "inventario"),
            new Item("Almacenes", Iconos.Tipo.ALMACEN, "almacenes"),
            new Item("Reportes", Iconos.Tipo.REPORTES, "reportes")
        };
        for (Item it : items) add(it);
        btnGuardar.addActionListener(e -> guardar.run());
        btnGuardar.setToolTipText("Escribe una copia del inventario en medicamentos.csv (Ctrl+S)");
        btnSalir.setSoloIcono(true);
        btnSalir.setToolTipText("Cerrar sesión");
        btnSalir.addActionListener(e -> cerrarSesion.run());
        add(btnGuardar);
        add(btnSalir);
        items[0].activo = true;
    }

    public void alElegir(Consumer<String> c) { this.alElegir = c; }

    public void seleccionar(String clave) {
        for (int i = 0; i < items.length; i++) {
            items[i].activo = items[i].clave.equals(clave);
            if (items[i].activo) seleccion = i;
        }
        repaint();
    }

    public void setAlertas(int n) { alertas = n; repaint(); }

    @Override public void doLayout() {
        int y = 124;
        for (Item it : items) {
            it.setBounds(14, y, ANCHO - 28, 46);
            y += 52;
        }
        btnGuardar.setBounds(14, getHeight() - 142, ANCHO - 28, 40);
        btnSalir.setBounds(ANCHO - 14 - 38 - 4, getHeight() - 82, 38, 38);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        g.setPaint(new GradientPaint(0, 0, Tema.LATERAL_1, 0, h, Tema.LATERAL_2));
        g.fillRect(0, 0, w, h);
        // formas decorativas sutiles
        g.setColor(new Color(255, 255, 255, 9));
        g.fill(new Ellipse2D.Float(-70, h - 260, 220, 220));
        g.setColor(new Color(45, 212, 191, 14));
        g.fill(new Ellipse2D.Float(w - 120, -60, 190, 190));
        // marca
        Iconos.logo(g, 22, 26, 46);
        g.setFont(Tema.negrita(20));
        g.setColor(Color.WHITE);
        g.drawString("FarmaStock", 80, 50);
        g.setFont(Tema.normal(11));
        g.setColor(new Color(0x8FB8B3));
        g.drawString("CONTROL DE INVENTARIO", 80, 66);
        g.setFont(Tema.negrita(10));
        g.setColor(new Color(0x6E9F99));
        g.drawString("MENÚ", 28, 108);
        // tarjeta de usuario
        int uy = h - 88;
        g.setColor(new Color(255, 255, 255, 16));
        g.fill(new RoundRectangle2D.Float(14, uy, w - 28, 62, 16, 16));
        g.setPaint(new GradientPaint(26, uy + 12, new Color(0x2DD4BF), 62, uy + 48, new Color(0x0E8C80)));
        g.fill(new Ellipse2D.Float(26, uy + 11, 40, 40));
        g.setFont(Tema.negrita(16));
        g.setColor(Color.WHITE);
        g.drawString("A", 26 + 20 - g.getFontMetrics().stringWidth("A") / 2, uy + 37);
        g.setFont(Tema.negrita(13));
        g.drawString("Administrador", 76, uy + 28);
        g.setFont(Tema.normal(11));
        g.setColor(new Color(0x34D399));
        g.fill(new Ellipse2D.Float(76, uy + 37, 7, 7));
        g.setColor(new Color(0x8FB8B3));
        g.drawString("Sesión activa", 89, uy + 44);
        g.dispose();
    }

    private final class Item extends JComponent {
        final String texto, clave;
        final Iconos.Tipo icono;
        boolean activo, hover;

        Item(String texto, Iconos.Tipo icono, String clave) {
            this.texto = texto;
            this.icono = icono;
            this.clave = clave;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { alElegir.accept(clave); }
            });
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            if (activo) {
                g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 40), w, 0, new Color(255, 255, 255, 18)));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 13, 13));
                g.setColor(Tema.ACENTO_CLARO);
                g.fill(new RoundRectangle2D.Float(-14, 11, 5, h - 22, 5, 5));
            } else if (hover) {
                g.setColor(new Color(255, 255, 255, 16));
                g.fill(new RoundRectangle2D.Float(0, 0, w, h, 13, 13));
            }
            Color c = activo ? Color.WHITE : hover ? new Color(0xE3F2F0) : new Color(0xA9CBC7);
            Iconos.de(icono, 20, activo ? Tema.ACENTO_CLARO : c).paintIcon(this, g, 16, (h - 20) / 2);
            g.setFont(activo ? Tema.negrita(14) : Tema.fuente(Font.BOLD, 14));
            g.setColor(c);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(texto, 48, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (clave.equals("inventario") && alertas > 0) {
                String n = String.valueOf(alertas);
                g.setFont(Tema.negrita(11));
                FontMetrics fb = g.getFontMetrics();
                int bw = Math.max(22, fb.stringWidth(n) + 14);
                g.setColor(new Color(0xEF4444));
                g.fill(new RoundRectangle2D.Float(w - bw - 14, (h - 20) / 2f, bw, 20, 20, 20));
                g.setColor(Color.WHITE);
                g.drawString(n, w - bw - 14 + (bw - fb.stringWidth(n)) / 2f, (h - fb.getHeight()) / 2f + fb.getAscent());
            }
            g.dispose();
        }
    }
}
