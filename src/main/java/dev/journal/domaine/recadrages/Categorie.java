package dev.journal.domaine.recadrages;

/** Les catégories de signaux, dans l'ordre de la fiche (RG-0011). */
public enum Categorie {

    TEXTE("Recadrages par le texte", "Recadrage par le texte"),
    INTERRUPTION("Interruptions", "Interruption"),
    REFUS("Refus", "Refus"),
    ERREUR_OUTIL("Erreurs d'outils", "Erreur d'outil"),
    COMMANDE_EN_ECHEC("Commandes en échec", "Commande en échec"),
    INSTRUCTION_REPETEE("Instructions répétées", "Instruction répétée"),
    REVERT("Reverts", "Revert");

    private final String titre;
    private final String singulier;

    Categorie(String titre, String singulier) {
        this.titre = titre;
        this.singulier = singulier;
    }

    /** Le nom d'un motif de la catégorie, au singulier. */
    public String singulier() {
        return singulier;
    }

    public String titre() {
        return titre;
    }
}
