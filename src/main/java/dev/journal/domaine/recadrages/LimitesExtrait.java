package dev.journal.domaine.recadrages;

/** RG-0010 : longueur maximale d'un texte cité et nombre maximal d'outils cités (Q10). */
public record LimitesExtrait(int caracteres, int outils) {

    public static final LimitesExtrait PAR_DEFAUT = new LimitesExtrait(1000, 10);
}
