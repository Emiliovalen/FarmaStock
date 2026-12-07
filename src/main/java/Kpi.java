import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.function.DoubleFunction;

/** Tarjeta de indicador con valor animado. */
public class Kpi extends Tarjeta {
    private final String titulo;
    private final Iconos.Tipo icono;
    private final Color color, suave;
    private double valor, mostrado;
    private DoubleFunction<String> formato = v -> Tema.numero(Math.round(v));
    private String detalle = "";
    private Color colorDetalle = Tema.TEXTO_TENUE;
    private final Timer anim;

    public Kpi(String titulo, Iconos.Tipo icono, Color color, Color suave) {
        super(0);
        this.titulo = titulo;
        this.icono = icono;
        this.color = color;
        this.suave = suave;
        anim = new Timer(16, e -> {
            mostrado += (valor - mostrado) * 0.16;
            if (Math.abs(valor - mostrado) < 0.5) { mostrado = valor; ((Timer) e.getSource()).stop(); }
            repaint();
        });
    }

    public void setFormato(DoubleFunction<String> f) { this.formato = f; }

    public void setValor(double v, String detalle, Color colorDetalle) {
        this.valor = v;
        this.detalle = detalle;
        this.colorDetalle = colorDetalle == null ? Tema.TEXTO_TENUE : colorDetalle;
        anim.start();
        repaint();
    }

    public void reiniciar() { mostrado = 0; anim.start(); }

    @Override public void removeNotify() { anim.stop(); super.removeNotify(); }

    @Override public Dimension getPreferredSize() { return new Dimension(200, 138); }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = Tema.calidad(g0);
        int s = SOMBRA;
        int x = s + 20, y = s + 18, w = getWidth() - 2 * s;
        g.setFont(Tema.normal(13));
        g.setColor(Tema.TEXTO_SUAVE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(Tema.ajustar(titulo, fm, w - 40 - 52), x, y + 22);
        g.setColor(suave);
        g.fill(new RoundRectangle2D.Float(s + w - 20 - 40, y - 2, 40, 40, 13, 13));
        Iconos.de(icono, 20, color).paintIcon(this, g, s + w - 20 - 30, y + 8);
        String val = formato.apply(mostrado);
        int tam = 30;
        g.setFont(Tema.negrita(tam));
        while (tam > 18 && g.getFontMetrics().stringWidth(val) > w - 40) g.setFont(Tema.negrita(--tam));
        g.setColor(Tema.TEXTO);
        g.drawString(val, x, y + 66);
        g.setFont(Tema.normal(12));
        g.setColor(colorDetalle);
        fm = g.getFontMetrics();
        g.drawString(Tema.ajustar(detalle, fm, w - 40), x, y + 90);
        g.dispose();
    }
}
