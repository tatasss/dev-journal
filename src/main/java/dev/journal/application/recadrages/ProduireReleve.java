package dev.journal.application.recadrages;

import dev.journal.application.RattachementProjet;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.application.recadrages.port.ReleveExistant;
import dev.journal.application.recadrages.port.SourceJournaux;
import dev.journal.domaine.CommitDetaille;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Detection;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.NomsDesProjets;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Recurrence;
import dev.journal.domaine.recadrages.Regroupement;
import dev.journal.domaine.recadrages.ReglesDuReleve;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Revert;
import dev.journal.domaine.recadrages.RevertDuProjet;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Produit le relevé des recadrages, tous projets, sur plusieurs semaines. */
public final class ProduireReleve {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final SourceJournaux source;
    private final RattachementProjet rattachement;
    private final HistoriqueGit git;
    private final MiseEnFormeReleve miseEnForme;
    private final DepotReleves depot;
    private final Period conservation;
    private final Detection detection;
    private final InstructionsRepetees instructionsRepetees;
    private final LimitesExtrait limites;
    private final ReglesDuReleve regles;

    public ProduireReleve(Clock horloge, ReglageReset reglage, SourceJournaux source, RattachementProjet rattachement,
                          HistoriqueGit git, MiseEnFormeReleve miseEnForme, DepotReleves depot, Period conservation,
                          ReglagesReleve reglages) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.source = source;
        this.rattachement = rattachement;
        this.git = git;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
        this.conservation = conservation;
        this.detection = new Detection(reglages.marqueurs());
        this.instructionsRepetees = new InstructionsRepetees(reglages.motsVides(), reglages.seuils());
        this.limites = reglages.limites();
        this.regles = new ReglesDuReleve(reglages.marqueurs().liste(), reglages.seuils(), reglages.limites());
    }

    /** Produit le relevé dont la dernière semaine est la dernière semaine complète selon l'horloge. */
    public ReleveProduit produire(NombreDeSemaines semaines) {
        return produire(semaines,
                Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone()).fin().toLocalDate());
    }

    /**
     * Produit le relevé dont la dernière semaine est celle désignée par {@code date}, comme dans rapportHebdo (une
     * date quelconque est ramenée à la fin de sa semaine), et renvoie l'emplacement du fichier.
     */
    public ReleveProduit produire(NombreDeSemaines semaines, LocalDate date) {
        LocalDate dateFin = Semaine.designeePar(date, reglage, horloge.getZone()).fin().toLocalDate();
        Periode periode = Periode.seTerminantLe(dateFin, semaines.valeur(), reglage, horloge.getZone());
        Path fichier = depot.ecrire(dateFin, semaines.valeur(), miseEnForme.mettreEnForme(releve(periode)));
        return appliquerConservation(fichier, new ReleveExistant(dateFin, semaines.valeur()));
    }

    /** Le relevé de la période : sessions analysées, occurrences, instructions répétées, reverts, motifs. */
    private Releve releve(Periode periode) {
        LectureJournaux lecture = source.journaux();
        SessionsAnalysees analysees = new SessionsAnalysees(lecture.journaux(), periode, rattachement);
        Set<Projet> projets = analysees.projets();
        List<Extrait> extraits = extraits(analysees, periode);
        List<Occurrence> occurrences = extraits.stream().map(Extrait::occurrence).toList();
        List<InstructionsRepetees.Groupe> groupes = instructionsRepetees.groupes(analysees.promptsDeLaPeriode());
        List<RevertDuProjet> reverts = reverts(projets, periode);
        List<MotifMesure> motifs = motifs(occurrences, groupes, reverts, analysees.projetsDesSessions(), periode);
        // RG-0012 : fichiers illisibles, tous confondus.
        return new Releve(periode, analysees.journaux().size(), projets.size(), analysees.plusAncienPrompt(),
                analysees.lignesIgnorees(), lecture.fichiersIllisibles(), occurrences, groupes, reverts,
                NomsDesProjets.de(projets), motifs, extraits, analysees.sessionsCitees(), regles);
    }

    /** RG-0009 : les motifs, chacun avec sa récurrence, dans l'ordre du relevé. */
    private static List<MotifMesure> motifs(List<Occurrence> occurrences, List<InstructionsRepetees.Groupe> groupes,
                                            List<RevertDuProjet> reverts, Map<String, Projet> projetsDesSessions,
                                            Periode periode) {
        return Regroupement.motifs(occurrences, groupes, reverts).stream()
                .map(motif -> new MotifMesure(motif, Recurrence.de(motif, projetsDesSessions, periode)))
                .sorted(MotifMesure.ORDRE)
                .toList();
    }

    /**
     * RG-0011 : supprime les relevés dont la fin précède aujourd'hui moins la durée de conservation, sauf celui qui
     * vient d'être produit.
     */
    private ReleveProduit appliquerConservation(Path fichier, ReleveExistant produit) {
        LocalDate limite = LocalDate.now(horloge).minus(conservation);
        List<ReleveExistant> perimes = depot.lister().stream()
                .filter(ancien -> !ancien.equals(produit) && ancien.dateFin().isBefore(limite)).toList();
        int supprimes = 0;
        for (ReleveExistant perime : perimes) {
            supprimes += depot.supprimer(perime) ? 1 : 0;
        }
        return new ReleveProduit(fichier, supprimes, perimes.size() - supprimes);
    }

    /**
     * RG-0010 : chaque occurrence de la période, située dans son projet et sa session. RG-0001 : seules les occurrences
     * datées dans la période sont relevées, dans les sessions analysées.
     */
    private List<Extrait> extraits(SessionsAnalysees analysees, Periode periode) {
        return analysees.journaux().stream()
                .flatMap(journal -> detection.occurrences(journal, analysees.reprises()).stream()
                        .filter(occurrence -> periode.contient(occurrence.horodatage()))
                        .map(occurrence -> extrait(journal, analysees.projet(journal), occurrence)))
                .toList();
    }

    private Extrait extrait(JournalSession journal, Optional<Projet> projet, Occurrence occurrence) {
        return new Extrait(occurrence, projet, journal.id(), journal.titreAffiche(),
                LocalDateTime.ofInstant(occurrence.horodatage(), horloge.getZone()), contexte(journal, occurrence));
    }

    /** RG-0010 : un recadrage ou une interruption cite ce qui le précède ; les autres signaux, non. */
    private Optional<Contexte> contexte(JournalSession journal, Occurrence occurrence) {
        return switch (occurrence.categorie()) {
            case TEXTE, INTERRUPTION -> Optional.of(Contexte.de(journal, occurrence.position(), limites.outils()));
            default -> Optional.empty();
        };
    }

    /** RG-0008 : les reverts de la période, dans le dépôt git de chaque projet analysé. */
    private List<RevertDuProjet> reverts(Set<Projet> projets, Periode periode) {
        // Un projet sans dépôt git n'a pas de revert.
        return projets.stream().filter(projet -> git.racineDepot(projet.chemin()).isPresent())
                .flatMap(projet -> revertsDuProjet(projet, periode)).toList();
    }

    private Stream<RevertDuProjet> revertsDuProjet(Projet projet, Periode periode) {
        List<CommitDetaille> commits = git.commitsDetailles(projet.chemin()).orElse(List.of());
        return commits.stream().filter(commit -> periode.contient(commit.commit().dateAuteur()))
                .flatMap(commit -> Revert.de(commit, commits).stream())
                .map(revert -> new RevertDuProjet(projet, revert));
    }
}
