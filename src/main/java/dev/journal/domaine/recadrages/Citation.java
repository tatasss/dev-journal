package dev.journal.domaine.recadrages;

/**
 * RG-0015, RG-0010 : un texte de session ou de git tel que le relevé le cite : masqué, puis tronqué à la limite.
 * {@code longueurOrigine} : la longueur du texte de la session, signalée quand il est tronqué.
 */
public record Citation(String extrait, boolean tronque, int longueurOrigine) {

    public static Citation de(String texte, int limite) {
        Texte tronque = Texte.limite(Masquage.masquer(texte).texte(), limite);
        return new Citation(tronque.extrait(), tronque.tronque(), texte.codePointCount(0, texte.length()));
    }
}
