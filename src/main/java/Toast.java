import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.WeakHashMap;

/** Notificación emergente no bloqueante (esquina inferior derecha). */
public final class Toast extends JComponent {
    public enum Tipo {
        EXITO(Tema.OK, Tema.OK_SUAVE, Iconos.Tipo.CHECK),
        ERROR(Tema.PELIGRO, Tema.PELIGRO_SUAVE, Iconos.Tipo.CERRAR),
        AVISO(Tema.AVISO, Tema.AVISO_SUAVE, Iconos.Tipo.ALERTA),
        INFO(Tema.INFO, Tema.INFO_SUAVE, Iconos.Tipo.INFO);
        final Color color, suave;
        final Iconos.Tipo icono;
        Tipo(Color c, Color s, Iconos.Tipo i) { color = c; suave = s; icono = i; }
    }

    private static final Map<JLayeredPane, Toast> ACTUALES = new WeakHashMap<>();

    private final JLayeredPane host;
    private final String mensaje;
    private final Tipo tipo;
    private long inicio;
    private final Timer timer;
    private final int ancho, alto;
    private static final int ENTRADA = 240, VIDA = 3600, SALIDA = 260;

    public static void mostrar(JLayeredPane host, String mensaje, Tipo tipo) {
        Toast anterior = ACTUALES.remove(host);
        if (anterior != null) anterior.quitar();
        Toast t = new Toast(host, mensaje, tipo);
        ACTUALES.put(host, t);
        host.add(t, JLayeredPane.DRAG_LAYER);
        t.ubicar(0);
        t.timer.start();
    }

    private Toast(JLayeredPane host, String mensaje, Tipo tipo) {
        this.host = host;
        this.mensaje = mensaje;
        this.tipo = tipo;
        setOpaque(false);
        FontMetrics fm = getFontMetrics(Tema.negrita(13));
        int texto = Math.min(420, fm.stringWidth(mensaje));
        ancho = texto + 16 + 36 + 22 + 16;
        alto = 56;
        inicio = System.currentTimeMillis();
        timer = new Timer(16, e -> paso());
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { inicio = System.currentTimeMillis() - VIDA; }
        });
    }

    private void paso() {
        long t = System.currentTimeMillis() - inicio;
        if (t > VIDA + SALIDA) { quitar(); return; }
        ubicar(t);
        repaint();
    }

    private float visibilidad(long t) {
        if (t < ENTRADA) return easeOut(t / (float) ENTRADA);
        if (t > VIDA) return 1f - Math.min(1f, (t - VIDA) / (float) SALIDA);
        return 1f;
    }

    private static float easeOut(float x) { return 1f - (float) Math.pow(1 - x, 3); }

    private void ubicar(long t) {
        float v = visibilidad(t);
        int desp = (int) ((1 - v) * 28);
        setBounds(host.getWidth() - ancho - 20 - Tarjeta.SOMBRA + desp, host.getHeight() - alto - 18 - Tarjeta.SOMBRA,
                ancho + 2 * Tarjeta.SOMBRA, alto + 2 * Tarjeta.SOMBRA);
    }

    private void quitar() {
        timer.stop();
        if (ACTUALES.get(host) == this) ACTUALES.remove(host);
        Container p = getParent();
        if (p != null) { p.remove(this); p.repaint(); }
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        long t = System.currentTimeMillis() - inicio;
        g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, visibilidad(t)))));
        int s = Tarjeta.SOMBRA;
        Tema.sombra(g, s, s, ancho, alto, 14, s, 4);
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(s, s, ancho, alto, 14, 14));
        g.setColor(Tema.BORDE);
        g.draw(new RoundRectangle2D.Float(s + .5f, s + .5f, ancho - 1, alto - 1, 14, 14));
        g.setColor(tipo.suave);
        g.fill(new java.awt.geom.Ellipse2D.Float(s + 14, s + 14, 28, 28));
        Iconos.de(tipo.icono, 16, tipo.color).paintIcon(this, g, s + 20, s + 20);
        g.setFont(Tema.negrita(13));
        g.setColor(Tema.TEXTO);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(Tema.ajustar(mensaje, fm, ancho - 70 - 16), s + 54, s + (alto - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }
}
