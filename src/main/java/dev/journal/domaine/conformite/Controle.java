package dev.journal.domaine.conformite;

/** Les contrôles du catalogue, dans l'ordre du bilan (conformite-RG-0006 à RG-0011). */
public enum Controle {
    C1("rouge avant vert"),
    C2("pas de commit sur un rouge"),
    C3("format du message de commit"),
    C4("pas de commit sur la branche principale"),
    C5("pas de git add global"),
    C6("pas de fichier modifié par script");

    private final String nom;

    Controle(String nom) {
        this.nom = nom;
    }

    public String nom() {
        return nom;
    }
}
