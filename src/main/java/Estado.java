import java.awt.Color;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Estado de vencimiento de un medicamento (semáforo). */
public enum Estado {
    VIGENTE("Vigente", Tema.OK, Tema.OK_SUAVE),
    POR_VENCER("Por vencer", Tema.AVISO, Tema.AVISO_SUAVE),
    VENCIDO("Vencido", Tema.PELIGRO, Tema.PELIGRO_SUAVE);

    /** Días de anticipación para considerar que un medicamento está por vencer. */
    public static final int DIAS_ALERTA = 30;

    public final String etiqueta;
    public final Color color;
    public final Color suave;

    Estado(String etiqueta, Color color, Color suave) {
        this.etiqueta = etiqueta;
        this.color = color;
        this.suave = suave;
    }

    public static Estado de(Medicamento m) {
        if (m.estaVencido()) return VENCIDO;
        if (m.venceEn(DIAS_ALERTA)) return POR_VENCER;
        return VIGENTE;
    }

    /** Días que faltan para vencer (negativo si ya venció). */
    public static long dias(Medicamento m) {
        return ChronoUnit.DAYS.between(LocalDate.now(), m.getFechaVencimiento());
    }

    /** Texto relativo: "En 5 días", "Vence hoy", "Hace 8 días". */
    public static String relativo(Medicamento m) {
        long d = dias(m);
        if (d == 0) return "Vence hoy";
        if (d == 1) return "Mañana";
        if (d > 1) return "En " + d + " días";
        if (d == -1) return "Ayer";
        return "Hace " + (-d) + " días";
    }
}
