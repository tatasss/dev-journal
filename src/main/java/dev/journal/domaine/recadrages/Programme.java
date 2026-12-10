package dev.journal.domaine.recadrages;

/** RG-0014 : le programme lancé par une commande shell, qui sert à regrouper les commandes en échec. */
public final class Programme {

    private Programme() {
    }

    public static String de(String commande) {
        return commande.strip().split("\\s+")[0];
    }
}
