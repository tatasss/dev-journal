package dev.journal.domaine.recadrages;

/** RG-0010 : un texte cité par le relevé, tronqué à la limite ; {@code longueurOrigine} : sa longueur complète. */
public record Texte(String extrait, int longueurOrigine) {

    /** Le texte, tronqué à {@code limite} caractères au plus. */
    public static Texte limite(String texte, int limite) {
        return new Texte(texte.length() > limite ? texte.substring(0, limite) : texte, texte.length());
    }

    public boolean tronque() {
        return extrait.length() < longueurOrigine;
    }
}
