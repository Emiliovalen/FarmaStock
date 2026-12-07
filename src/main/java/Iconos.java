import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Iconos vectoriales dibujados con Java2D (nítidos a cualquier tamaño, sin depender de fuentes). */
public final class Iconos {
    private Iconos() { }

    public enum Tipo {
        INICIO, INVENTARIO, ALMACEN, REPORTES, AGREGAR, EDITAR, VENDER, ELIMINAR, BUSCAR, RELOJ, ALERTA,
        IMPORTAR, EXPORTAR, GUARDAR, SALIR, CHECK, CERRAR, OJO, OJO_OCULTO, USUARIO, CANDADO,
        FLECHA_IZQ, FLECHA_DER, FLECHA_ABAJO, BILLETE, CAPAS, PASTILLA, CALENDARIO, ETIQUETA, INFO,
        MAS, ESCUDO, ARCHIVO, CATEGORIA, VACIO
    }

    public static Icon de(Tipo tipo, int tam, Color color) {
        return new IconoVector(tipo, tam, color);
    }

    private record IconoVector(Tipo tipo, int tam, Color color) implements Icon {
        @Override public int getIconWidth() { return tam; }
        @Override public int getIconHeight() { return tam; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = Tema.calidad(g);
            g2.translate(x, y);
            dibujar(g2, tipo, tam, color);
            g2.dispose();
        }
    }

    /** Dibuja el icono en un cuadro de tam x tam (con origen en 0,0 de g). */
    public static void dibujar(Graphics2D g, Tipo t, double tam, Color color) {
        double s = tam / 24.0;
        g.scale(s, s);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (t) {
            case INICIO -> {
                g.draw(poli(false, 3.5, 11.5, 12, 4, 20.5, 11.5));
                g.draw(poli(false, 5.5, 10, 5.5, 20, 10, 20, 10, 14.5, 14, 14.5, 14, 20, 18.5, 20, 18.5, 10));
            }
            case INVENTARIO -> {
                g.draw(poli(true, 12, 3, 20, 7.5, 12, 12, 4, 7.5));
                g.draw(poli(false, 4, 7.5, 4, 16.5, 12, 21, 12, 12));
                g.draw(poli(false, 20, 7.5, 20, 16.5, 12, 21));
            }
            case ALMACEN -> {
                g.draw(poli(false, 2.5, 9.5, 12, 4, 21.5, 9.5));
                g.draw(poli(false, 4.5, 10.5, 4.5, 20, 19.5, 20, 19.5, 10.5));
                g.draw(poli(false, 9, 20, 9, 13.5, 15, 13.5, 15, 20));
            }
            case REPORTES -> {
                g.draw(poli(false, 4, 4, 4, 20, 20, 20));
                g.draw(new Line2D.Double(8.5, 16, 8.5, 12));
                g.draw(new Line2D.Double(12.5, 16, 12.5, 8));
                g.draw(new Line2D.Double(16.5, 16, 16.5, 10.5));
            }
            case AGREGAR -> {
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
            }
            case EDITAR -> {
                g.draw(poli(true, 4, 20, 5, 15.5, 15.5, 5, 19, 8.5, 8.5, 19));
                g.draw(new Line2D.Double(13, 7.5, 16.5, 11));
            }
            case VENDER -> {
                g.draw(poli(false, 3, 4, 5.5, 4, 8, 16, 18.5, 16, 20.5, 8, 6.4, 8));
                g.draw(new Ellipse2D.Double(8.2, 18.5, 2.6, 2.6));
                g.draw(new Ellipse2D.Double(15.7, 18.5, 2.6, 2.6));
            }
            case ELIMINAR -> {
                g.draw(new Line2D.Double(4, 7, 20, 7));
                g.draw(poli(false, 9, 7, 9, 4.5, 15, 4.5, 15, 7));
                g.draw(poli(false, 6, 7, 7, 20, 17, 20, 18, 7));
                g.draw(new Line2D.Double(10.2, 11, 10.2, 16));
                g.draw(new Line2D.Double(13.8, 11, 13.8, 16));
            }
            case BUSCAR -> {
                g.draw(new Ellipse2D.Double(4, 4, 13, 13));
                g.draw(new Line2D.Double(15.5, 15.5, 20.5, 20.5));
            }
            case RELOJ -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(poli(false, 12, 7, 12, 12, 15.5, 14));
            }
            case ALERTA -> {
                g.draw(poli(true, 12, 3.5, 21.5, 20, 2.5, 20));
                g.draw(new Line2D.Double(12, 10, 12, 14.2));
                g.fill(new Ellipse2D.Double(11, 16.2, 2, 2));
            }
            case IMPORTAR -> {
                g.draw(new Line2D.Double(12, 4, 12, 15));
                g.draw(poli(false, 7.5, 10.5, 12, 15, 16.5, 10.5));
                g.draw(poli(false, 4.5, 16, 4.5, 19.5, 19.5, 19.5, 19.5, 16));
            }
            case EXPORTAR -> {
                g.draw(new Line2D.Double(12, 15, 12, 4));
                g.draw(poli(false, 7.5, 8.5, 12, 4, 16.5, 8.5));
                g.draw(poli(false, 4.5, 16, 4.5, 19.5, 19.5, 19.5, 19.5, 16));
            }
            case GUARDAR -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 4); p.lineTo(16.5, 4); p.lineTo(20, 7.5); p.lineTo(20, 19);
                p.quadTo(20, 20, 19, 20); p.lineTo(5, 20); p.quadTo(4, 20, 4, 19); p.lineTo(4, 5);
                p.quadTo(4, 4, 5, 4); p.closePath();
                g.draw(p);
                g.draw(poli(false, 8, 4, 8, 9, 15, 9, 15, 4));
                g.draw(poli(false, 7, 20, 7, 14, 17, 14, 17, 20));
            }
            case SALIR -> {
                g.draw(poli(false, 10, 4, 5, 4, 5, 20, 10, 20));
                g.draw(new Line2D.Double(9, 12, 20, 12));
                g.draw(poli(false, 16.5, 8.5, 20, 12, 16.5, 15.5));
            }
            case CHECK -> g.draw(poli(false, 5, 12.5, 10, 17.5, 19, 7));
            case CERRAR -> {
                g.draw(new Line2D.Double(6, 6, 18, 18));
                g.draw(new Line2D.Double(18, 6, 6, 18));
            }
            case OJO, OJO_OCULTO -> {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 12); p.curveTo(5, 6.5, 9, 5, 12, 5); p.curveTo(15, 5, 19, 6.5, 22, 12);
                p.curveTo(19, 17.5, 15, 19, 12, 19); p.curveTo(9, 19, 5, 17.5, 2, 12); p.closePath();
                g.draw(p);
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                if (t == Tipo.OJO_OCULTO) {
                    g.setColor(Tema.SUPERFICIE);
                    g.setStroke(new BasicStroke(4.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Line2D.Double(4.5, 4.5, 19.5, 19.5));
                    g.setColor(color);
                    g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Line2D.Double(4.5, 4.5, 19.5, 19.5));
                }
            }
            case USUARIO -> {
                g.draw(new Ellipse2D.Double(8.2, 4.2, 7.6, 7.6));
                Path2D p = new Path2D.Double();
                p.moveTo(4.5, 20); p.curveTo(4.5, 15.5, 8, 14, 12, 14); p.curveTo(16, 14, 19.5, 15.5, 19.5, 20);
                g.draw(p);
            }
            case CANDADO -> {
                g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 3, 3));
                Path2D p = new Path2D.Double();
                p.moveTo(8, 11); p.lineTo(8, 8); p.curveTo(8, 3.5, 16, 3.5, 16, 8); p.lineTo(16, 11);
                g.draw(p);
                g.fill(new Ellipse2D.Double(11, 14.5, 2, 2));
            }
            case FLECHA_IZQ -> g.draw(poli(false, 14.5, 6, 8.5, 12, 14.5, 18));
            case FLECHA_DER -> g.draw(poli(false, 9.5, 6, 15.5, 12, 9.5, 18));
            case FLECHA_ABAJO -> g.draw(poli(false, 6, 9.5, 12, 15.5, 18, 9.5));
            case BILLETE -> {
                g.draw(new RoundRectangle2D.Double(3, 6, 18, 12, 3, 3));
                g.draw(new Ellipse2D.Double(9.4, 9.4, 5.2, 5.2));
                g.fill(new Ellipse2D.Double(5.6, 11.2, 1.6, 1.6));
                g.fill(new Ellipse2D.Double(16.8, 11.2, 1.6, 1.6));
            }
            case CAPAS -> {
                g.draw(poli(true, 12, 3, 21, 8, 12, 13, 3, 8));
                g.draw(poli(false, 3, 12, 12, 17, 21, 12));
                g.draw(poli(false, 3, 16, 12, 21, 21, 16));
            }
            case PASTILLA -> {
                AffineTransform at = g.getTransform();
                g.rotate(Math.toRadians(-45), 12, 12);
                g.draw(new RoundRectangle2D.Double(3, 7.5, 18, 9, 9, 9));
                g.draw(new Line2D.Double(12, 7.5, 12, 16.5));
                g.setTransform(at);
            }
            case CALENDARIO -> {
                g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 3, 3));
                g.draw(new Line2D.Double(3.5, 10, 20.5, 10));
                g.draw(new Line2D.Double(8, 3, 8, 7));
                g.draw(new Line2D.Double(16, 3, 16, 7));
            }
            case ETIQUETA, CATEGORIA -> {
                g.draw(poli(true, 3, 12, 12, 3, 21, 3, 21, 12, 12, 21));
                g.fill(new Ellipse2D.Double(15.2, 6.2, 2.6, 2.6));
            }
            case INFO -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 11, 12, 16));
                g.fill(new Ellipse2D.Double(11, 6.8, 2, 2));
            }
            case MAS -> {
                g.fill(new Ellipse2D.Double(3.6, 10.6, 2.8, 2.8));
                g.fill(new Ellipse2D.Double(10.6, 10.6, 2.8, 2.8));
                g.fill(new Ellipse2D.Double(17.6, 10.6, 2.8, 2.8));
            }
            case ESCUDO -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3); p.lineTo(20, 6); p.lineTo(20, 12); p.curveTo(20, 16.5, 16.5, 19.5, 12, 21);
                p.curveTo(7.5, 19.5, 4, 16.5, 4, 12); p.lineTo(4, 6); p.closePath();
                g.draw(p);
                g.draw(poli(false, 8.5, 12, 11, 14.5, 15.5, 9.5));
            }
            case ARCHIVO -> {
                g.draw(poli(true, 6, 3, 14, 3, 19, 8, 19, 21, 6, 21));
                g.draw(poli(false, 14, 3, 14, 8, 19, 8));
                g.draw(new Line2D.Double(9, 13, 16, 13));
                g.draw(new Line2D.Double(9, 17, 16, 17));
            }
            case VACIO -> {
                g.draw(poli(true, 12, 3, 20, 7.5, 12, 12, 4, 7.5));
                g.draw(poli(false, 4, 7.5, 4, 16.5, 12, 21, 20, 16.5, 20, 7.5));
                g.draw(new Line2D.Double(12, 12, 12, 21));
            }
        }
    }

    private static Path2D poli(boolean cerrar, double... pts) {
        Path2D p = new Path2D.Double();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        if (cerrar) p.closePath();
        return p;
    }

    // ---- Logo de la marca ----
    public static void logo(Graphics2D g, double x, double y, double tam) {
        g = (Graphics2D) g.create();
        g.translate(x, y);
        RoundRectangle2D fondo = new RoundRectangle2D.Double(0, 0, tam, tam, tam * 0.30, tam * 0.30);
        g.setPaint(new GradientPaint(0, 0, new Color(0x2DD4BF), (float) tam, (float) tam, new Color(0x0B7A70)));
        g.fill(fondo);
        g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 70), 0, (float) (tam * 0.6), new Color(255, 255, 255, 0)));
        g.fill(fondo);
        g.rotate(Math.toRadians(-40), tam / 2, tam / 2);
        double w = tam * 0.64, h = tam * 0.28, px = (tam - w) / 2, py = (tam - h) / 2;
        Shape capsula = new RoundRectangle2D.Double(px, py, w, h, h, h);
        g.setColor(Color.WHITE);
        g.fill(capsula);
        Shape clip = g.getClip();
        g.clip(new Rectangle2D.Double(tam / 2, py - 1, w, h + 2));
        g.setColor(new Color(0xBFEFE8));
        g.fill(capsula);
        g.setClip(clip);
        g.setColor(new Color(0x0B7A70));
        g.setStroke(new BasicStroke((float) Math.max(1.2, tam * 0.03)));
        g.draw(new Line2D.Double(tam / 2, py + h * 0.12, tam / 2, py + h * 0.88));
        g.dispose();
    }

    public static BufferedImage logoImagen(int tam) {
        BufferedImage img = new BufferedImage(tam, tam, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = Tema.calidad(img.getGraphics());
        logo(g, 0, 0, tam);
        g.dispose();
        return img;
    }
}
