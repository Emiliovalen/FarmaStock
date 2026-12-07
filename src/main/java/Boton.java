import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;

/** Botón moderno con esquinas redondeadas, icono vectorial y transición suave al pasar el mouse. */
public class Boton extends JButton {
    public enum Estilo { PRIMARIO, SECUNDARIO, PELIGRO, PELIGRO_SUAVE, SUAVE, LATERAL }

    private final Estilo estilo;
    private final Iconos.Tipo tipoIcono;
    private boolean compacto;
    private boolean soloIcono;
    private boolean cargando;
    private float hover;
    private float angulo;
    private boolean porRaton;
    private final Timer animHover;
    private Timer animCarga;

    public Boton(String texto, Iconos.Tipo icono, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        this.tipoIcono = icono;
        setFont(Tema.negrita(13));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);

        animHover = new Timer(15, e -> {
            float objetivo = (getModel().isRollover() || getModel().isPressed()) && isEnabled() ? 1f : 0f;
            hover += (objetivo - hover) * 0.35f;
            if (Math.abs(objetivo - hover) < 0.02f) { hover = objetivo; ((Timer) e.getSource()).stop(); }
            repaint();
        });
        getModel().addChangeListener(e -> { if (!animHover.isRunning()) animHover.start(); });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { porRaton = true; }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { porRaton = false; repaint(); }
            @Override public void focusGained(FocusEvent e) { repaint(); }
        });
    }

    public Boton compacto() { this.compacto = true; revalidate(); return this; }

    public Boton(String texto, Estilo estilo) { this(texto, null, estilo); }

    public void setSoloIcono(boolean v) {
        if (soloIcono != v) { soloIcono = v; revalidate(); repaint(); }
    }

    public void setCargando(boolean v) {
        cargando = v;
        if (v) {
            if (animCarga == null) animCarga = new Timer(20, e -> { angulo = (angulo + 9) % 360; repaint(); });
            animCarga.start();
        } else if (animCarga != null) animCarga.stop();
        setEnabled(!v);
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int h = compacto ? 34 : 40;
        int icono = tipoIcono != null || cargando ? 18 : 0;
        boolean texto = !soloIcono && getText() != null && !getText().isEmpty();
        int w = (compacto ? 14 : 18) * 2;
        if (icono > 0) w += icono;
        if (icono > 0 && texto) w += 8;
        if (texto) w += fm.stringWidth(getText());
        if (!texto) w = Math.max(h, w);
        return new Dimension(w, h);
    }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    private Color[] colores() {
        // {fondo, fondoHover, texto, borde}
        return switch (estilo) {
            case PRIMARIO -> new Color[]{Tema.PRIMARIO, getModel().isPressed() ? Tema.PRIMARIO_PRESS : Tema.PRIMARIO_HOVER, Color.WHITE, null};
            case SECUNDARIO -> new Color[]{Color.WHITE, new Color(0xF4F8F9), Tema.TEXTO, Tema.BORDE};
            case PELIGRO -> new Color[]{Tema.PELIGRO, new Color(0xB82D2D), Color.WHITE, null};
            case PELIGRO_SUAVE -> new Color[]{Color.WHITE, Tema.PELIGRO_SUAVE, Tema.PELIGRO, Tema.BORDE};
            case SUAVE -> new Color[]{Tema.alfa(Tema.TEXTO_SUAVE, 0), new Color(0xE8EEF1), Tema.TEXTO_SUAVE, null};
            case LATERAL -> new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 30), new Color(0xC9E3E0), null};
        };
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        Color[] c = colores();
        float alfa = isEnabled() || cargando ? 1f : 0.45f;
        if (cargando) alfa = 0.9f;
        g.setComposite(AlphaComposite.SrcOver.derive(alfa));
        Shape forma = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 10, 10);
        g.setColor(Tema.mezclar(c[0], c[1], hover));
        g.fill(forma);
        if (c[3] != null) {
            g.setColor(Tema.mezclar(c[3], estilo == Estilo.PELIGRO_SUAVE ? Tema.alfa(Tema.PELIGRO, 90) : new Color(0xC6D2D8), hover));
            g.setStroke(new BasicStroke(1f));
            g.draw(forma);
        }
        if (isFocusOwner() && !porRaton && isEnabled()) {
            g.setColor(Tema.alfa(Tema.PRIMARIO, 140));
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(-1.5f + 1, -1.5f + 1, w + 1, h + 1, 12, 12));
        }
        FontMetrics fm = g.getFontMetrics(getFont());
        boolean texto = !soloIcono && getText() != null && !getText().isEmpty();
        int icono = tipoIcono != null || cargando ? 18 : 0;
        int contenido = icono + (icono > 0 && texto ? 8 : 0) + (texto ? fm.stringWidth(getText()) : 0);
        int x = (w - contenido) / 2;
        if (icono > 0) {
            int y = (h - icono) / 2;
            if (cargando) {
                g.setColor(c[2]);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(x + 2, y + 2, icono - 4, icono - 4, -angulo, 270, Arc2D.OPEN));
            } else {
                Iconos.de(tipoIcono, icono, c[2]).paintIcon(this, g, x, y);
            }
            x += icono + 8;
        }
        if (texto) {
            g.setFont(getFont());
            g.setColor(c[2]);
            g.drawString(getText(), x, (h - fm.getHeight()) / 2 + fm.getAscent());
        }
        g.dispose();
    }
}
