import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/** Utilidades para dibujar insignias (píldoras) de estado. */
public final class Pildora {
    private Pildora() { }

    /** Dibuja una píldora con texto (y punto opcional) centrada verticalmente en cy. Devuelve su ancho. */
    public static int dibujar(Graphics2D g, String texto, int x, int cy, Font fuente, Color fg, Color bg, boolean punto, int maxAncho) {
        g.setFont(fuente);
        FontMetrics fm = g.getFontMetrics();
        int pad = 10, h = fm.getHeight() + 6;
        int extra = punto ? 12 : 0;
        String t = Tema.ajustar(texto, fm, maxAncho - 2 * pad - extra);
        int w = fm.stringWidth(t) + 2 * pad + extra;
        g.setColor(bg);
        g.fill(new RoundRectangle2D.Float(x, cy - h / 2f, w, h, h, h));
        int tx = x + pad;
        if (punto) {
            g.setColor(fg);
            g.fill(new Ellipse2D.Float(tx, cy - 3, 6, 6));
            tx += 12;
        }
        g.setColor(fg);
        g.drawString(t, tx, cy - h / 2 + 3 + fm.getAscent());
        return w;
    }

    public static int dibujar(Graphics2D g, Estado e, int x, int cy) {
        return dibujar(g, e.etiqueta, x, cy, Tema.negrita(12), e.color, e.suave, true, 200);
    }
}
