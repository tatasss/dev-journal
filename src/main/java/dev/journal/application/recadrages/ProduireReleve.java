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
import dev.journal.domaine.recadrages.Echange;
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
import dev.journal.domaine.recadrages.Reprises;
import dev.journal.domaine.recadrages.Revert;
import dev.journal.domaine.recadrages.RevertDuProjet;
import dev.journal.domaine.recadrages.SessionCitee;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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
        LectureJournaux lecture = source.journaux();
        // RG-0007 : seuls les prompts propres à la session comptent, pas ceux qu'elle a recopiés d'une autre.
        Reprises reprises = Reprises.de(lecture.journaux());
        List<JournalSession> analysees = lecture.journaux().stream()
                .filter(journal -> journal.prompts().stream().anyMatch(prompt ->
                        reprises.propre(journal, prompt) && periode.contient(prompt.horodatage())))
                .toList();
        // rapportHebdo-RG-0002 : le projet de chaque session analysée, calculé une fois (un appel git chacun).
        Map<JournalSession, Optional<Projet>> projets = new IdentityHashMap<>();
        analysees.forEach(journal -> projets.put(journal, journal.repertoireLancement().map(rattachement::projetDesigne)));
        Set<Projet> projetsAnalyses = projets.values().stream().flatMap(Optional::stream).collect(Collectors.toSet());
        // RG-0012 : lignes ignorées des sessions analysées seulement ; fichiers illisibles, tous confondus.
        int lignesIgnorees = analysees.stream().mapToInt(JournalSession::lignesIgnorees).sum();
        List<Extrait> extraits = extraits(analysees, projets, reprises, periode);
        List<Occurrence> occurrences = extraits.stream().map(Extrait::occurrence).toList();
        List<InstructionsRepetees.Groupe> groupes =
                instructionsRepetees.groupes(promptsDeLaPeriode(analysees, reprises, periode));
        List<RevertDuProjet> reverts = reverts(projetsAnalyses, periode);
        Map<String, Projet> projetsDesSessions = projetsDesSessions(analysees, projets);
        List<MotifMesure> motifs = Regroupement.motifs(occurrences, groupes, reverts).stream()
                .map(motif -> new MotifMesure(motif, Recurrence.de(motif, projetsDesSessions, periode)))
                .sorted(MotifMesure.ORDRE)
                .toList();
        Releve releve = new Releve(periode, analysees.size(), projetsAnalyses.size(), plusAncienPrompt(analysees),
                lignesIgnorees, lecture.fichiersIllisibles(), occurrences, groupes, reverts,
                NomsDesProjets.de(projetsAnalyses), motifs, extraits, sessionsCitees(analysees, projets), regles);
        Path fichier = depot.ecrire(dateFin, semaines.valeur(), miseEnForme.mettreEnForme(releve));
        return appliquerConservation(fichier, new ReleveExistant(dateFin, semaines.valeur()));
    }

    /**
     * RG-0011 : supprime les relevés dont la fin précède aujourd'hui moins la durée de conservation, sauf celui qui
     * vient d'être produit.
     */
    private ReleveProduit appliquerConservation(Path fichier, ReleveExistant produit) {
        LocalDate limite = LocalDate.now(horloge).minus(conservation);
        int supprimes = 0;
        int nonSupprimes = 0;
        for (ReleveExistant ancien : depot.lister()) {
            if (!ancien.equals(produit) && ancien.dateFin().isBefore(limite)) {
                if (depot.supprimer(ancien)) {
                    supprimes++;
                } else {
                    nonSupprimes++;
                }
            }
        }
        return new ReleveProduit(fichier, supprimes, nonSupprimes);
    }

    /**
     * RG-0010 : chaque occurrence de la période, située dans son projet et sa session. RG-0001 : seules les occurrences
     * datées dans la période sont relevées, dans les sessions analysées.
     */
    private List<Extrait> extraits(List<JournalSession> analysees, Map<JournalSession, Optional<Projet>> projets,
                                   Reprises reprises, Periode periode) {
        List<Extrait> extraits = new ArrayList<>();
        for (JournalSession journal : analysees) {
            Optional<Projet> projet = projets.get(journal);
            for (Occurrence occurrence : detection.occurrences(journal, reprises)) {
                if (periode.contient(occurrence.horodatage())) {
                    Optional<Contexte> contexte = switch (occurrence.categorie()) {
                        case TEXTE, INTERRUPTION -> Optional.of(
                                Contexte.de(journal, occurrence.position(), limites.outils()));
                        default -> Optional.empty();
                    };
                    extraits.add(new Extrait(occurrence, projet, journal.id(), journal.titreAffiche(),
                            LocalDateTime.ofInstant(occurrence.horodatage(), horloge.getZone()), contexte));
                }
            }
        }
        return extraits;
    }

    /** RG-0008 : les reverts de la période, dans le dépôt git de chaque projet analysé. */
    private List<RevertDuProjet> reverts(Set<Projet> projets, Periode periode) {
        List<RevertDuProjet> reverts = new ArrayList<>();
        for (Projet projet : projets) {
            if (git.racineDepot(projet.chemin()).isEmpty()) {
                continue; // Un projet sans dépôt git n'a pas de revert.
            }
            List<CommitDetaille> commits = git.commitsDetailles(projet.chemin()).orElse(List.of());
            for (CommitDetaille commit : commits) {
                if (periode.contient(commit.commit().dateAuteur())) {
                    Revert.de(commit, commits).ifPresent(revert -> reverts.add(new RevertDuProjet(projet, revert)));
                }
            }
        }
        return reverts;
    }

    /** RG-0006 : les prompts propres de la période, seuls comparés. */
    private static List<InstructionsRepetees.Candidat> promptsDeLaPeriode(List<JournalSession> analysees,
                                                                          Reprises reprises, Periode periode) {
        return analysees.stream()
                .flatMap(journal -> journal.prompts().stream()
                        .filter(prompt -> reprises.propre(journal, prompt) && periode.contient(prompt.horodatage()))
                        .map(prompt -> new InstructionsRepetees.Candidat(journal.id(), prompt)))
                .toList();
    }

    /** RG-0001 : le plus ancien prompt humain des sessions analysées, pour voir si la période est couverte. */
    private static Optional<Instant> plusAncienPrompt(List<JournalSession> journaux) {
        return journaux.stream()
                .flatMap(journal -> journal.prompts().stream())
                .map(Echange.Prompt::horodatage)
                .min(Comparator.naturalOrder());
    }

    /** RG-0010 : le titre affiché et le projet de chaque session analysée. */
    private static Map<String, SessionCitee> sessionsCitees(List<JournalSession> analysees,
                                                            Map<JournalSession, Optional<Projet>> projets) {
        Map<String, SessionCitee> sessions = new HashMap<>();
        for (JournalSession journal : analysees) {
            sessions.put(journal.id(), new SessionCitee(journal.titreAffiche(), projets.get(journal)));
        }
        return sessions;
    }

    /** RG-0009 : le projet de chaque session analysée, pour compter les projets d'un motif. */
    private static Map<String, Projet> projetsDesSessions(List<JournalSession> analysees,
                                                         Map<JournalSession, Optional<Projet>> projets) {
        Map<String, Projet> parSession = new HashMap<>();
        for (JournalSession journal : analysees) {
            projets.get(journal).ifPresent(projet -> parSession.put(journal.id(), projet));
        }
        return parSession;
    }
}
