package dev.journal.application;

import dev.journal.application.port.DepotRapports;
import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.Projet;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

/** Produit le rapport d'un projet pour une semaine. */
public final class ProduireRapport {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final MiseEnForme miseEnForme;
    private final DepotRapports depot;

    public ProduireRapport(Clock horloge, ReglageReset reglage, MiseEnForme miseEnForme, DepotRapports depot) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
    }

    /** Produit le rapport de la dernière semaine complète et renvoie l'emplacement du fichier. */
    public Path produire(Projet projet) {
        return produire(projet, Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone()));
    }

    /** Produit le rapport de la semaine se terminant à {@code dateFin} et renvoie l'emplacement du fichier. */
    public Path produire(Projet projet, LocalDate dateFin) {
        return produire(projet, Semaine.seTerminantLe(dateFin, reglage, horloge.getZone()));
    }

    private Path produire(Projet projet, Semaine semaine) {
        String contenu = miseEnForme.mettreEnForme(new RapportHebdo(projet, semaine));
        return depot.ecrire(projet, semaine.fin().toLocalDate(), contenu);
    }
}
