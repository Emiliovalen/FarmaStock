import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * Cuadro de diálogo moderno que se dibuja sobre la ventana (con fondo atenuado), no bloquea el hilo
 * de la interfaz y permite mostrar errores de validación dentro del mismo diálogo.
 */
public final class Modal {
    /** Acción al aceptar: devuelve un mensaje de error (el diálogo sigue abierto) o null para cerrar. */
    public interface Accion { String ejecutar(); }

    private static final Map<JLayeredPane, Modal> ABIERTOS = new WeakHashMap<>();

    private final JLayeredPane host;
    private final String titulo, subtitulo;
    private final Iconos.Tipo icono;
    private final Color acento, acentoSuave;
    private JComponent cuerpo;
    private int ancho = 480;
    private String textoAceptar;
    private Boton.Estilo estiloAceptar = Boton.Estilo.PRIMARIO;
    private Accion accion;
    private String textoCancelar = "Cancelar";
    private boolean soloCerrar;
    private JComponent enfoque;

    private Capa capa;
    private ErrorBanner error;
    private Boton botonAceptar;

    private Modal(JLayeredPane host, String titulo, String subtitulo, Iconos.Tipo icono, Color acento, Color suave) {
        this.host = host;
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.icono = icono;
        this.acento = acento;
        this.acentoSuave = suave;
    }

    public static Modal crear(JLayeredPane host, String titulo, String subtitulo, Iconos.Tipo icono) {
        return new Modal(host, titulo, subtitulo, icono, Tema.PRIMARIO, Tema.PRIMARIO_SUAVE);
    }

    public static Modal crear(JLayeredPane host, String titulo, String subtitulo, Iconos.Tipo icono, Color acento, Color suave) {
        return new Modal(host, titulo, subtitulo, icono, acento, suave);
    }

    public Modal cuerpo(JComponent c) { this.cuerpo = c; return this; }
    public Modal ancho(int a) { this.ancho = a; return this; }
    public Modal enfocar(JComponent c) { this.enfoque = c; return this; }
    public Modal aceptar(String texto, Boton.Estilo estilo, Accion a) { textoAceptar = texto; estiloAceptar = estilo; accion = a; return this; }
    public Modal cancelar(String texto) { textoCancelar = texto; return this; }
    public Modal soloCerrar(String texto) { soloCerrar = true; textoCancelar = texto; return this; }

    // ---- Atajos ----
    public static void confirmar(JLayeredPane host, String titulo, String mensaje, Iconos.Tipo icono, Color acento, Color suave,
                                 String textoAceptar, Boton.Estilo estilo, Runnable alAceptar) {
        JLabel l = new JLabel("<html><body style='width:360px'>" + mensaje + "</body></html>");
        l.setFont(Tema.normal(13));
        l.setForeground(Tema.TEXTO_SUAVE);
        crear(host, titulo, null, icono, acento, suave).cuerpo(l).ancho(450)
                .aceptar(textoAceptar, estilo, () -> { alAceptar.run(); return null; }).mostrar();
    }

    public static void informar(JLayeredPane host, String titulo, String subtitulo, Iconos.Tipo icono, Color acento, Color suave, JComponent cuerpo) {
        crear(host, titulo, subtitulo, icono, acento, suave).cuerpo(cuerpo).ancho(520).soloCerrar("Entendido").mostrar();
    }

    // ---- Ciclo de vida ----
    public void mostrar() {
        Modal previo = ABIERTOS.remove(host);
        if (previo != null && previo.capa != null) previo.capa.quitar();
        capa = new Capa();
        ABIERTOS.put(host, this);
        host.add(capa, JLayeredPane.MODAL_LAYER);
        capa.setBounds(0, 0, host.getWidth(), host.getHeight());
        capa.arrancar();
        SwingUtilities.invokeLater(() -> {
            JComponent f = enfoque != null ? enfoque : (botonAceptar != null ? botonAceptar : capa.tarjeta);
            f.requestFocusInWindow();
        });
    }

    public void cerrar() { if (capa != null) capa.cerrar(); }

    public void mostrarError(String mensaje) {
        if (error != null) error.mostrar(mensaje);
        if (capa != null) capa.sacudir();
    }

    // ---- Componentes internos ----
    private final class Capa extends JComponent {
        final Tarjeta tarjeta;
        float progreso;
        final Timer timer;
        boolean cerrando;
        ComponentListener oyente;
        int sacudida;

        Capa() {
            setOpaque(false);
            setLayout(null);
            addMouseListener(new MouseAdapter() { });
            addMouseMotionListener(new MouseMotionAdapter() { });
            addMouseWheelListener(e -> { });
            tarjeta = new Tarjeta(0) {
                @Override public Dimension getPreferredSize() {
                    Dimension d = super.getPreferredSize();
                    return new Dimension(ancho + 2 * SOMBRA, d.height);
                }
            };
            tarjeta.setBorder(BorderFactory.createEmptyBorder(Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA));
            tarjeta.setFocusCycleRoot(true);
            tarjeta.setFocusable(true);
            tarjeta.add(construir(), BorderLayout.CENTER);
            add(tarjeta);

            InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            ActionMap am = getActionMap();
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrar");
            am.put("cerrar", new AbstractAction() { public void actionPerformed(ActionEvent e) { cerrar(); } });
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "aceptar");
            am.put("aceptar", new AbstractAction() {
                public void actionPerformed(ActionEvent e) { if (botonAceptar != null && botonAceptar.isEnabled()) botonAceptar.doClick(); }
            });

            oyente = new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) { setBounds(0, 0, host.getWidth(), host.getHeight()); }
            };
            host.addComponentListener(oyente);
            timer = new Timer(14, e -> paso());
        }

        JComponent construir() {
            JPanel raiz = new JPanel(new BorderLayout());
            raiz.setOpaque(false);

            // Cabecera
            JPanel cab = new JPanel(null) {
                @Override public Dimension getPreferredSize() { return new Dimension(ancho, subtitulo != null ? 84 : 76); }
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = Tema.calidad(g0);
                    g.setColor(acentoSuave);
                    g.fill(new Ellipse2D.Float(24, 22, 44, 44));
                    Iconos.de(icono, 22, acento).paintIcon(this, g, 35, 33);
                    g.setFont(Tema.negrita(18));
                    g.setColor(Tema.TEXTO);
                    FontMetrics fm = g.getFontMetrics();
                    int y = subtitulo != null ? 38 : 50;
                    g.drawString(Tema.ajustar(titulo, fm, ancho - 160), 82, y);
                    if (subtitulo != null) {
                        g.setFont(Tema.normal(13));
                        g.setColor(Tema.TEXTO_SUAVE);
                        g.drawString(Tema.ajustar(subtitulo, g.getFontMetrics(), ancho - 160), 82, 59);
                    }
                    g.dispose();
                }
            };
            cab.setOpaque(false);
            Boton x = new Boton("", Iconos.Tipo.CERRAR, Boton.Estilo.SUAVE).compacto();
            x.setSoloIcono(true);
            x.setToolTipText("Cerrar (Esc)");
            x.addActionListener(e -> cerrar());
            x.setBounds(ancho - 52, 18, 34, 34);
            cab.add(x);
            raiz.add(cab, BorderLayout.NORTH);

            // Cuerpo
            JPanel centro = new JPanel(new BorderLayout(0, 12));
            centro.setOpaque(false);
            centro.setBorder(BorderFactory.createEmptyBorder(2, 24, 4, 24));
            if (cuerpo != null) centro.add(cuerpo, BorderLayout.CENTER);
            error = new ErrorBanner();
            centro.add(error, BorderLayout.SOUTH);
            raiz.add(centro, BorderLayout.CENTER);

            // Pie
            JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)) {
                @Override protected void paintComponent(Graphics g) {
                    g.setColor(Tema.BORDE_SUAVE);
                    g.fillRect(0, 0, getWidth(), 1);
                }
            };
            pie.setOpaque(false);
            pie.setBorder(BorderFactory.createEmptyBorder(16, 14, 18, 14));
            Boton cancelar = new Boton(textoCancelar, soloCerrar ? Boton.Estilo.PRIMARIO : Boton.Estilo.SECUNDARIO);
            cancelar.addActionListener(e -> cerrar());
            pie.add(cancelar);
            if (!soloCerrar && accion != null) {
                botonAceptar = new Boton(textoAceptar, estiloAceptar);
                botonAceptar.addActionListener(e -> {
                    error.ocultar();
                    String msg;
                    try {
                        msg = accion.ejecutar();
                    } catch (RuntimeException ex) {
                        ex.printStackTrace();
                        msg = "No se pudo completar la operacion: "
                                + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
                    }
                    if (msg == null) cerrar(); else mostrarError(msg);
                });
                pie.add(botonAceptar);
            } else if (soloCerrar) {
                botonAceptar = cancelar;
            }
            JPanel pieMarco = new JPanel(new BorderLayout());
            pieMarco.setOpaque(false);
            pieMarco.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
            pieMarco.add(pie, BorderLayout.CENTER);
            raiz.add(pieMarco, BorderLayout.SOUTH);
            return raiz;
        }

        void arrancar() { timer.start(); revalidate(); }

        void paso() {
            if (cerrando) progreso -= 0.14f; else progreso += 0.11f;
            if (progreso >= 1f) { progreso = 1f; if (!cerrando) timer.stop(); }
            if (progreso <= 0f) { quitar(); return; }
            repaint();
            doLayout();
        }

        void cerrar() {
            if (cerrando) return;
            cerrando = true;
            timer.start();
        }

        void quitar() {
            timer.stop();
            host.removeComponentListener(oyente);
            if (ABIERTOS.get(host) == Modal.this) ABIERTOS.remove(host);
            Container p = getParent();
            if (p != null) { p.remove(this); p.repaint(); }
        }

        void sacudir() {
            final int[] pasos = {-9, 9, -7, 7, -4, 4, 0};
            final int[] i = {0};
            Timer t = new Timer(30, null);
            t.addActionListener(e -> {
                sacudida = pasos[i[0]++];
                doLayout();
                if (i[0] >= pasos.length) t.stop();
            });
            t.start();
        }

        @Override public void doLayout() {
            Dimension d = tarjeta.getPreferredSize();
            int h = Math.min(d.height, getHeight() - 30);
            float e = 1f - (float) Math.pow(1 - Math.max(0, Math.min(1, progreso)), 3);
            int x = (getWidth() - d.width) / 2 + sacudida;
            int y = (getHeight() - h) / 2 + Math.round((1 - e) * 16);
            tarjeta.setBounds(x, Math.max(10, y), d.width, h);
        }

        @Override protected void paintComponent(Graphics g) {
            float e = Math.max(0, Math.min(1, progreso));
            g.setColor(new Color(6, 29, 27, Math.round(130 * e)));
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        @Override protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, progreso * 1.4f))));
            super.paintChildren(g2);
            g2.dispose();
        }
    }

    /** Franja roja que muestra errores de validación dentro del diálogo. */
    private static final class ErrorBanner extends JComponent {
        private String texto;

        ErrorBanner() { setOpaque(false); }

        void mostrar(String t) { texto = t; revalidate(); repaint(); }
        void ocultar() { texto = null; revalidate(); repaint(); }

        private java.util.List<String> lineas(int ancho) {
            java.util.List<String> l = new java.util.ArrayList<>();
            FontMetrics fm = getFontMetrics(Tema.negrita(13));
            StringBuilder actual = new StringBuilder();
            for (String palabra : texto.split(" ")) {
                String prueba = actual.length() == 0 ? palabra : actual + " " + palabra;
                if (fm.stringWidth(prueba) > ancho && actual.length() > 0) { l.add(actual.toString()); actual = new StringBuilder(palabra); }
                else actual = new StringBuilder(prueba);
            }
            if (actual.length() > 0) l.add(actual.toString());
            return l;
        }

        @Override public Dimension getPreferredSize() {
            if (texto == null) return new Dimension(0, 0);
            int w = Math.max(200, getWidth() > 0 ? getWidth() : 430);
            int n = Math.min(3, lineas(w - 54).size());
            return new Dimension(100, 26 + n * 18);
        }

        @Override protected void paintComponent(Graphics g0) {
            if (texto == null) return;
            Graphics2D g = Tema.calidad(g0);
            g.setColor(Tema.PELIGRO_SUAVE);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
            g.setColor(Tema.alfa(Tema.PELIGRO, 70));
            g.draw(new RoundRectangle2D.Float(.5f, .5f, getWidth() - 1, getHeight() - 1, 12, 12));
            Iconos.de(Iconos.Tipo.ALERTA, 18, Tema.PELIGRO).paintIcon(this, g, 12, 12);
            g.setFont(Tema.negrita(13));
            g.setColor(new Color(0x9B2020));
            FontMetrics fm = g.getFontMetrics();
            java.util.List<String> ls = lineas(getWidth() - 54);
            for (int i = 0; i < Math.min(3, ls.size()); i++) g.drawString(ls.get(i), 40, 13 + fm.getAscent() + i * 18);
            g.dispose();
        }
    }
}
