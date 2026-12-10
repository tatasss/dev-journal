package dev.journal.application.recadrages;

import java.util.Optional;

/** recadrages-RG-0001 : nombre de semaines de la période, tel qu'il a été lu. */
public record NombreDeSemaines(int valeur, Optional<String> avertissement) {

    /** Valeur par défaut. */
    public static final int PAR_DEFAUT = 4;

    /** Lit le nombre de semaines donné par l'utilisateur ; {@code null} s'il n'en a pas donné. */
    public static NombreDeSemaines lire(String valeur) {
        if (valeur == null) {
            return new NombreDeSemaines(PAR_DEFAUT, Optional.empty());
        }
        return new NombreDeSemaines(Integer.parseInt(valeur), Optional.empty());
    }
}
