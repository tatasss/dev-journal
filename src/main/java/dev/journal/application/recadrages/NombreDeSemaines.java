package dev.journal.application.recadrages;

import java.util.Optional;

/** recadrages-RG-0001 : nombre de semaines de la période, tel qu'il a été lu. */
public record NombreDeSemaines(int valeur, Optional<String> avertissement) {

    /** Lit le nombre de semaines donné par l'utilisateur. */
    public static NombreDeSemaines lire(String valeur) {
        return new NombreDeSemaines(Integer.parseInt(valeur), Optional.empty());
    }
}
