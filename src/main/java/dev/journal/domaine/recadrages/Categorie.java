package dev.journal.domaine.recadrages;

/** Les catégories de signaux, dans l'ordre de la fiche (RG-0011). */
public enum Categorie {

    TEXTE("Recadrages par le texte"),
    INTERRUPTION("Interruptions"),
    REFUS("Refus"),
    ERREUR_OUTIL("Erreurs d'outils"),
    COMMANDE_EN_ECHEC("Commandes en échec"),
    INSTRUCTION_REPETEE("Instructions répétées"),
    REVERT("Reverts");

    private final String titre;

    Categorie(String titre) {
        this.titre = titre;
    }

    public String titre() {
        return titre;
    }
}
