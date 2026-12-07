import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

/** Sistema de diseño de FarmaStock: colores, tipografía y utilidades de dibujo. */
public final class Tema {
    private Tema() { }

    // ---- Paleta ----
    public static final Color FONDO = new Color(0xF3F6F8);
    public static final Color SUPERFICIE = Color.WHITE;
    public static final Color BORDE = new Color(0xE1E7EB);
    public static final Color BORDE_SUAVE = new Color(0xEDF1F4);
    public static final Color TEXTO = new Color(0x12262B);
    public static final Color TEXTO_SUAVE = new Color(0x5A6E76);
    public static final Color TEXTO_TENUE = new Color(0x93A4AB);

    public static final Color PRIMARIO = new Color(0x0E8C80);
    public static final Color PRIMARIO_HOVER = new Color(0x0B766C);
    public static final Color PRIMARIO_PRESS = new Color(0x095F57);
    public static final Color PRIMARIO_SUAVE = new Color(0xE0F4F1);
    public static final Color ACENTO_CLARO = new Color(0x2DD4BF);

    public static final Color LATERAL_1 = new Color(0x0D3F3B);
    public static final Color LATERAL_2 = new Color(0x061D1B);

    public static final Color OK = new Color(0x129A4B);
    public static final Color OK_SUAVE = new Color(0xE0F5E9);
    public static final Color AVISO = new Color(0xC97A00);
    public static final Color AVISO_SUAVE = new Color(0xFFF0D1);
    public static final Color PELIGRO = new Color(0xD43838);
    public static final Color PELIGRO_SUAVE = new Color(0xFDE6E6);
    public static final Color INFO = new Color(0x2F6BDE);
    public static final Color INFO_SUAVE = new Color(0xE4ECFC);
    public static final Color VIOLETA = new Color(0x7A57D6);
    public static final Color VIOLETA_SUAVE = new Color(0xEEE8FB);

    public static final Color[] SERIE = {
        new Color(0x0E8C80), new Color(0x2F6BDE), new Color(0x7A57D6),
        new Color(0xE0922A), new Color(0xD9487A), new Color(0x5B7B8A)
    };

    // ---- Tipografía ----
    private static final String FAMILIA = elegirFamilia();

    private static String elegirFamilia() {
        String[] preferidas = {"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Roboto", "Fira Sans", "Noto Sans", "DejaVu Sans"};
        java.util.Set<String> disponibles = new java.util.HashSet<>(
                java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : preferidas) if (disponibles.contains(f)) return f;
        return Font.SANS_SERIF;
    }

    public static Font fuente(int estilo, float tam) {
        return new Font(FAMILIA, estilo, 1).deriveFont(estilo, tam);
    }

    public static Font normal(float t) { return fuente(Font.PLAIN, t); }
    public static Font negrita(float t) { return fuente(Font.BOLD, t); }

    // ---- Dibujo ----
    public static Graphics2D calidad(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    public static Color alfa(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color mezclar(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    /** Sombra suave bajo un rectángulo redondeado. */
    public static void sombra(Graphics2D g, int x, int y, int w, int h, int arco, int radio, int alfaCapa) {
        Color base = new Color(0x0A2A2E);
        for (int i = radio; i >= 1; i--) {
            g.setColor(alfa(base, alfaCapa));
            g.fill(new RoundRectangle2D.Float(x - i, y - i + radio / 3f, w + 2 * i, h + 2 * i, arco + i, arco + i));
        }
    }

    public static String ajustar(String s, FontMetrics fm, int ancho) {
        if (s == null) return "";
        if (fm.stringWidth(s) <= ancho) return s;
        String pts = "…";
        int n = s.length();
        while (n > 0 && fm.stringWidth(s.substring(0, n) + pts) > ancho) n--;
        return n <= 0 ? pts : s.substring(0, n).trim() + pts;
    }

    public static void texto(Graphics2D g, String s, int x, int baseY) {
        g.drawString(s, x, baseY);
    }

    // ---- Formatos ----
    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};
    private static final String[] MESES_LARGO = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
        "agosto", "septiembre", "octubre", "noviembre", "diciembre"};
    private static final String[] DIAS = {"lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    public static String mesLargo(int mes) { return MESES_LARGO[mes - 1]; }

    public static String soles(double v) {
        return String.format(Locale.US, "S/ %,.2f", v);
    }

    public static String numero(long v) {
        return String.format(Locale.US, "%,d", v);
    }

    public static String fecha(LocalDate f) {
        return f.getDayOfMonth() + " " + MESES[f.getMonthValue() - 1] + " " + f.getYear();
    }

    public static String fechaLarga(LocalDate f) {
        return DIAS[f.getDayOfWeek().getValue() - 1] + ", " + f.getDayOfMonth() + " de "
                + MESES_LARGO[f.getMonthValue() - 1] + " de " + f.getYear();
    }

    /** Minúsculas y sin tildes, para búsquedas tolerantes. */
    public static String normalizar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
