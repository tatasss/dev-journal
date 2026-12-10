package dev.journal.persistance.markdown;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Les nombres du relevé, écrits comme dans rapportHebdo. */
final class Nombres {

    private Nombres() {
    }

    /** {@code 1 session}, {@code 1 200 sessions} : chiffres groupés par trois, nom accordé. */
    static String compte(long nombre, String nom) {
        return nombre(nombre) + " " + nom + (nombre > 1 ? "s" : "");
    }

    /** {@code aucune ligne ignorée}, {@code 1 ligne ignorée}, {@code 1 200 lignes ignorées}. */
    static String aucunOuCompte(long nombre, String aucun, String singulier, String pluriel) {
        if (nombre == 0) {
            return aucun;
        }
        return nombre(nombre) + " " + (nombre == 1 ? singulier : pluriel);
    }

    /** Chiffres groupés par trois, séparés par une espace ordinaire, comme rapportHebdo. */
    static String nombre(long nombre) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", symboles).format(nombre);
    }
}
