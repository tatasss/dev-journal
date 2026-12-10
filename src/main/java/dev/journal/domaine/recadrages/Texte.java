package dev.journal.domaine.recadrages;

/**
 * RG-0010 : un texte cité par le relevé, tronqué à la limite ; {@code longueurOrigine} : sa longueur complète. Les
 * longueurs comptent des caractères Unicode, pour ne jamais couper un émoji en deux.
 */
public record Texte(String extrait, int longueurOrigine) {

    /** Le texte, tronqué à {@code limite} caractères au plus. */
    public static Texte limite(String texte, int limite) {
        int longueur = texte.codePointCount(0, texte.length());
        String extrait = longueur > limite ? texte.substring(0, texte.offsetByCodePoints(0, limite)) : texte;
        return new Texte(extrait, longueur);
    }

    public boolean tronque() {
        return extrait.codePointCount(0, extrait.length()) < longueurOrigine;
    }
}
