package dev.journal.application;

import dev.journal.application.port.DepotRapports;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.SessionDeLaSemaine;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Produit le rapport d'un projet pour une semaine. */
public final class ProduireRapport {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final RattachementProjet rattachement;
    private final HistoriqueGit git;
    private final MiseEnForme miseEnForme;
    private final DepotRapports depot;
    private final Period conservation;

    public ProduireRapport(Clock horloge, ReglageReset reglage, RattachementProjet rattachement, HistoriqueGit git,
                           MiseEnForme miseEnForme, DepotRapports depot, Period conservation) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.rattachement = rattachement;
        this.git = git;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
        this.conservation = conservation;
    }

    /** Produit le rapport de la dernière semaine complète et renvoie l'emplacement du fichier. */
    public RapportProduit produire(Projet projet) {
        return produire(projet, Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone()));
    }

    /** Produit le rapport de la semaine désignée par {@code date} et renvoie l'emplacement du fichier. */
    public RapportProduit produire(Projet projet, LocalDate date) {
        return produire(projet, Semaine.designeePar(date, reglage, horloge.getZone()));
    }

    private RapportProduit produire(Projet designe, Semaine semaine) {
        Projet projet = rattachement.projetDesigne(designe.chemin());
        LectureSessions lecture = rattachement.lectureDu(projet);
        List<SessionDeLaSemaine> sessions = lecture.sessions().stream()
                .filter(session -> session.faitPartieDe(semaine))
                .sorted(Comparator.comparing(session -> session.promptsDans(semaine).getFirst().horodatage()))
                .map(session -> SessionDeLaSemaine.de(session, semaine))
                .toList();
        // RG-0008 : commits dont la date d'auteur est dans la semaine.
        Optional<List<Commit>> commits = git.commits(projet.chemin()).map(tous -> tous.stream()
                .filter(commit -> semaine.contient(commit.dateAuteur()))
                .sorted(Comparator.comparing(Commit::dateAuteur))
                .toList());
        String contenu = miseEnForme.mettreEnForme(
                new RapportHebdo(projet, semaine, sessions, commits, lecture.fichiersIllisibles()));
        LocalDate dateFin = semaine.fin().toLocalDate();
        Path fichier = depot.ecrire(projet, dateFin, contenu);
        return supprimerAnciens(fichier, projet, dateFin);
    }

    /**
     * RG-0011 : supprime les rapports du projet dont la semaine s'est terminée avant aujourd'hui moins la durée,
     * sauf celui qui vient d'être produit ; ceux qu'un autre programme empêche de supprimer restent en place et sont
     * comptés à part (ils seront retentés à la production suivante).
     */
    private RapportProduit supprimerAnciens(Path fichier, Projet projet, LocalDate produit) {
        LocalDate limite = LocalDate.now(horloge).minus(conservation);
        List<LocalDate> anciens = depot.lister(projet).stream()
                .filter(dateFin -> dateFin.isBefore(limite) && !dateFin.equals(produit))
                .toList();
        int supprimes = 0;
        for (LocalDate dateFin : anciens) {
            if (depot.supprimer(projet, dateFin)) {
                supprimes++;
            }
        }
        return new RapportProduit(fichier, supprimes, anciens.size() - supprimes);
    }
}
