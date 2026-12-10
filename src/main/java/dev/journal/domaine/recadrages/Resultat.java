package dev.journal.domaine.recadrages;

import java.util.Optional;

/** Ce qu'a donné un appel d'outil (docs/tech/recadrages.md, « Lecture »). */
public sealed interface Resultat {

    /** L'outil a abouti ; rien n'est relevé. */
    record Reussi() implements Resultat {
    }

    /**
     * RG-0004 : l'action a été bloquée avant d'être exécutée ; ce n'est ni une erreur ni une commande en échec.
     * Le hook et son message pour un hook, la catégorie pour le classifieur.
     */
    record Refus(Origine origine, Optional<String> hook, Optional<String> message, Optional<String> categorie)
            implements Resultat {
    }

    /** RG-0004 : qui a bloqué l'action. */
    enum Origine {
        HOOK("hook"), CLASSIFIEUR("classifieur"), VERIFICATION_SECURITE("vérification de sécurité"),
        UTILISATEUR("utilisateur");

        private final String libelle;

        Origine(String libelle) {
            this.libelle = libelle;
        }

        public String libelle() {
            return libelle;
        }
    }

    /** RG-0005 : l'outil n'a pas pu exécuter l'appel ; le message d'erreur, sans balises. */
    record Erreur(String message) implements Resultat {
    }

    /** RG-0014 : la commande s'est exécutée et s'est terminée avec un code non nul ; première ligne de sa sortie. */
    record EchecCommande(long code, Optional<String> premiereLigne) implements Resultat {
    }

    /** RG-0003 : l'utilisateur a arrêté l'outil ; ce n'est ni une erreur ni une commande en échec. */
    record Interrompu() implements Resultat {
    }
}
