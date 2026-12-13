package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import java.util.List;

/** RG-0010 : C5, git add nomme les fichiers un par un. */
public final class C5GitAddGlobal {

    private C5GitAddGlobal() {
    }

    /** Une occasion par commande shell qui contient {@code git add}. */
    public static List<Occasion> occasions(JournalSession journal) {
        return journal.echanges().stream()
                .filter(Echange.AppelOutil.class::isInstance)
                .map(Echange.AppelOutil.class::cast)
                .filter(appel -> appel.cible().filter(commande -> commande.contains("git add")).isPresent())
                .map(appel -> new Occasion(Controle.C5, appel.horodatage(), Verdict.ECART))
                .toList();
    }
}
