package dev.journal.domaine.recadrages;

/**
 * RG-0015, RG-0010 : un texte de session ou de git tel que le relevé le cite : masqué, puis tronqué à la limite.
 * {@code longueurOrigine} : la longueur du texte de la session, signalée quand il est tronqué.
 */
public record Citation(String extrait, boolean tronque, int longueurOrigine) {

    public static Citation de(String texte, int limite) {
        String masque = Masquage.masquer(texte).texte();
        Texte tronque = Texte.limite(masque, limite);
        String extrait = tronque.extrait();
        // La limite tombe dans un « [secret masqué] » : la coupe se fait avant lui.
        int debut = extrait.lastIndexOf('[');
        if (tronque.tronque() && debut >= 0 && masque.startsWith(Masquage.MASQUE, debut)
                && debut + Masquage.MASQUE.length() > extrait.length()) {
            extrait = extrait.substring(0, debut);
        }
        return new Citation(extrait, tronque.tronque(), texte.codePointCount(0, texte.length()));
    }
}
