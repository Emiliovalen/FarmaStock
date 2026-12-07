import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Panel tipo tarjeta: fondo blanco, borde fino y sombra suave. */
public class Tarjeta extends JPanel {
    public static final int SOMBRA = 8;
    private final int arco = 16;
    private Color acento;
    private Color fondo = Color.WHITE;

    public Tarjeta() { this(20); }

    public Tarjeta(int relleno) {
        super(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(SOMBRA + relleno - 4, SOMBRA + relleno, SOMBRA + relleno + 2, SOMBRA + relleno));
    }

    public Tarjeta conFondo(Color c) { this.fondo = c; return this; }
    public Tarjeta conAcento(Color c) { this.acento = c; return this; }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int x = SOMBRA, y = SOMBRA - 2, w = getWidth() - 2 * SOMBRA, h = getHeight() - 2 * SOMBRA;
        Tema.sombra(g, x, y, w, h, arco, SOMBRA, 3);
        RoundRectangle2D.Float forma = new RoundRectangle2D.Float(x, y, w, h, arco, arco);
        g.setColor(fondo);
        g.fill(forma);
        g.setColor(Tema.BORDE);
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Float(x + .5f, y + .5f, w - 1, h - 1, arco, arco));
        if (acento != null) {
            g.setClip(forma);
            g.setColor(acento);
            g.fillRect(x, y, w, 4);
        }
        g.dispose();
    }

    /** Encabezado estándar de una tarjeta: título + subtítulo opcional. */
    public static JComponent titulo(String titulo, String subtitulo) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(titulo);
        t.setFont(Tema.negrita(15));
        t.setForeground(Tema.TEXTO);
        t.setAlignmentX(0f);
        p.add(t);
        if (subtitulo != null) {
            p.add(Box.createVerticalStrut(2));
            JLabel s = new JLabel(subtitulo);
            s.setFont(Tema.normal(12));
            s.setForeground(Tema.TEXTO_TENUE);
            s.setAlignmentX(0f);
            p.add(s);
        }
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        return p;
    }
}
