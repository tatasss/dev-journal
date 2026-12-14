package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.application.conformite.port.HistoriqueCommits;
import dev.journal.application.conformite.port.LectureConformite;
import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.application.conformite.port.SourceConformite;
import dev.journal.application.recadrages.NombreDeSemaines;
import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.application.recadrages.port.ReleveExistant;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.conformite.Action;
import dev.journal.domaine.conformite.Actions;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.CommandeShell;
import dev.journal.domaine.conformite.CommitDuDepot;
import dev.journal.domaine.conformite.CommitsDeSession;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.conformite.ReglagesDesControles;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Produit le bilan de conformité, tous projets, sur plusieurs semaines. */
public final class ProduireBilan {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final SourceConformite source;
    private final RattachementProjet rattachement;
    private final MiseEnFormeBilan miseEnForme;
    private final DepotReleves depot;
    private final Period conservation;
    private final ReglagesConformite reglages;
    private final HistoriqueCommits historique;

    public ProduireBilan(Clock horloge, ReglageReset reglage, SourceConformite source, RattachementProjet rattachement,
                         MiseEnFormeBilan miseEnForme, DepotReleves depot, Period conservation,
                         ReglagesConformite reglages, HistoriqueCommits historique) {
        this.reglages = reglages;
        this.historique = historique;
        this.horloge = horloge;
        this.reglage = reglage;
        this.source = source;
        this.rattachement = rattachement;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
        this.conservation = conservation;
    }

    /** Sans historique de commits : aucun commit de dépôt lu (C3). */
    public ProduireBilan(Clock horloge, ReglageReset reglage, SourceConformite source, RattachementProjet rattachement,
                         MiseEnFormeBilan miseEnForme, DepotReleves depot, Period conservation,
                         ReglagesConformite reglages) {
        this(horloge, reglage, source, rattachement, miseEnForme, depot, conservation, reglages, SANS_HISTORIQUE);
    }

    private static final HistoriqueCommits SANS_HISTORIQUE = new HistoriqueCommits() {
        @Override
        public Optional<List<CommitDuDepot>> commits(Path depot) {
            return Optional.empty();
        }

        @Override
        public Optional<Path> racineCopieDeTravail(Path repertoire) {
            return Optional.empty();
        }
    };

    /** Produit le bilan dont la dernière semaine est la dernière semaine complète selon l'horloge. */
    public BilanProduit produire(NombreDeSemaines semaines) {
        return produire(semaines,
                Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone()).fin().toLocalDate());
    }

    /**
     * Produit le bilan dont la dernière semaine est celle désignée par {@code date} (une date quelconque est ramenée
     * à la fin de sa semaine), et renvoie l'emplacement du fichier.
     */
    public BilanProduit produire(NombreDeSemaines semaines, LocalDate date) {
        LocalDate dateFin = Semaine.designeePar(date, reglage, horloge.getZone()).fin().toLocalDate();
        Periode periode = Periode.seTerminantLe(dateFin, semaines.valeur(), reglage, horloge.getZone());
        Path fichier = depot.ecrire(dateFin, semaines.valeur(), miseEnForme.mettreEnForme(bilan(periode)));
        return appliquerConservation(fichier, new ReleveExistant(dateFin, semaines.valeur()));
    }

    /**
     * RG-0014 : supprime les bilans dont la fin précède aujourd'hui moins la durée de conservation, sauf celui qui
     * vient d'être produit.
     */
    private BilanProduit appliquerConservation(Path fichier, ReleveExistant produit) {
        LocalDate limite = LocalDate.now(horloge).minus(conservation);
        List<ReleveExistant> perimes = depot.lister().stream()
                .filter(ancien -> !ancien.equals(produit) && ancien.dateFin().isBefore(limite)).toList();
        int supprimes = 0;
        for (ReleveExistant perime : perimes) {
            supprimes += depot.supprimer(perime) ? 1 : 0;
        }
        return new BilanProduit(fichier, supprimes, perimes.size() - supprimes);
    }

    /** RG-0002 : la portée réglée, chaque chemin ramené au projet qu'il désigne (sous-répertoire, worktree). */
    private Portee portee() {
        return new Portee(projets(reglages.activations()), projets(reglages.exclusions()));
    }

    private Map<Controle, Set<Projet>> projets(Map<Controle, List<Path>> chemins) {
        Map<Controle, Set<Projet>> projets = new EnumMap<>(Controle.class);
        chemins.forEach((controle, liste) -> projets.put(controle,
                liste.stream().map(rattachement::projetDesigne).collect(Collectors.toSet())));
        return projets;
    }

    /** RG-0001 : seules les occasions datées dans la période, dans les sessions analysées, comptent. */
    private Bilan bilan(Periode periode) {
        LectureConformite lecture = source.lire();
        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(
                lecture.journaux().stream().map(JournalConformite::journal).toList(), periode, rattachement);
        Portee portee = portee();
        // RG-0012 : actions calculées sur toutes les sessions lues, pour écarter les appels recopiés.
        Actions actions = Actions.de(lecture.journaux());
        Map<JournalSession, JournalConformite> conformite = new IdentityHashMap<>();
        lecture.journaux().forEach(journal -> conformite.put(journal.journal(), journal));
        List<Occasion> occasions = new ArrayList<>();
        List<Instant> commitsSansLancement = new ArrayList<>();
        Map<Projet, Optional<List<CommitDuDepot>>> commitsDuDepot = new HashMap<>();
        for (JournalSession journal : sessions.journaux()) {
            Optional<Projet> projet = sessions.projet(journal);
            List<Action> deLaSession = actions.de(conformite.get(journal));
            List<CommitsDeSession.CommitDeSession> commitsDeSession =
                    commitsDeSession(projet, deLaSession, portee, commitsDuDepot);
            Stream.concat(occasionsDe(deLaSession, commitsDeSession).stream(),
                            occasionsDeC1(journal, projet, deLaSession, portee, commitsDeSession).stream())
                    .filter(occasion -> portee.appliquee(occasion.controle(), projet))
                    .filter(occasion -> periode.contient(occasion.date()))
                    .map(occasion -> situee(occasion, projet, journal)).forEach(occasions::add);
            if (portee.appliquee(Controle.C2, projet)) {
                reglages.c2().analyser(deLaSession).commitsSansLancement().stream()
                        .filter(periode::contient).forEach(commitsSansLancement::add);
            }
        }
        occasions.addAll(occasionsDeC3(sessions.projets(), portee, periode));
        // RG-0016 : lignes ignorées des sessions analysées seulement ; fichiers illisibles, tous confondus.
        return new Bilan(periode, sessions.journaux().size(), sessions.projets().size(), sessions.plusAncienPrompt(),
                sessions.journaux().stream().mapToInt(JournalSession::lignesIgnorees).sum(),
                lecture.fichiersIllisibles(), portee, occasions, reglages.ecartsMax(), commitsSansLancement,
                new ReglagesDesControles(reglages.c1(), reglages.c2(), reglages.c3(), reglages.c4(), reglages.c5(),
                        reglages.c6()));
    }

    /**
     * RG-0008 : les commits du dépôt de chaque projet analysé où C3 s'applique, datés de leur date d'auteur ; l'écart
     * reçoit le projet.
     */
    private List<Occasion> occasionsDeC3(Set<Projet> projets, Portee portee, Periode periode) {
        // RG-0012 : un commit n'est lu qu'une fois quand deux projets ont le même dépôt ; ordre des projets stable.
        Set<String> dejaLus = new HashSet<>();
        return projets.stream().filter(projet -> portee.appliquee(Controle.C3, Optional.of(projet)))
                .sorted(Comparator.comparing(projet -> projet.chemin().toString()))
                .flatMap(projet -> reglages.c3()
                        .occasions(historique.commits(projet.chemin()).orElse(List.of()).stream()
                                .filter(commit -> dejaLus.add(commit.hash())).toList()).stream()
                        .filter(occasion -> periode.contient(occasion.date()))
                        .map(occasion -> new Occasion(occasion.controle(), occasion.date(), occasion.verdict(),
                                occasion.ecart().map(ecart -> ecart.duProjet(projet)))))
                .toList();
    }

    /**
     * RG-0005 : les commits de session d'une session dont le projet active C1 ou C4 ; les commits du dépôt du projet,
     * lus une fois, sont appariés à ses commandes de commit.
     */
    private List<CommitsDeSession.CommitDeSession> commitsDeSession(Optional<Projet> projet, List<Action> actions,
                                                                    Portee portee,
                                                                    Map<Projet, Optional<List<CommitDuDepot>>> commitsDuDepot) {
        if (projet.isEmpty()
                || !portee.appliquee(Controle.C1, projet) && !portee.appliquee(Controle.C4, projet)) {
            return List.of();
        }
        Optional<List<CommitDuDepot>> commits = commitsDuDepot.computeIfAbsent(projet.get(),
                leProjet -> historique.commits(leProjet.chemin()));
        // RG-0016 : sans dépôt, les commandes de commit ne créent pas de commit de session.
        if (commits.isEmpty()) {
            return List.of();
        }
        List<CommitsDeSession.CommandeDeCommit> commandes = actions.stream()
                .filter(action -> CommandeShell.de(action.appel().cible().orElse("")).estUnCommit())
                .map(action -> new CommitsDeSession.CommandeDeCommit(action.appel().id(), action.date(),
                        action.fin(), action.resultat()))
                .toList();
        return CommitsDeSession.apparier(commandes, commits.get());
    }

    /**
     * RG-0006 : C1 porte sur les commits de session d'une session dont le projet l'active ; les chemins modifiés sont
     * rapportés à la racine de sa copie de travail.
     */
    private List<Occasion> occasionsDeC1(JournalSession journal, Optional<Projet> projet, List<Action> actions,
                                         Portee portee, List<CommitsDeSession.CommitDeSession> commitsDeSession) {
        if (projet.isEmpty() || !portee.appliquee(Controle.C1, projet)) {
            return List.of();
        }
        Path repertoire = journal.repertoireLancement().orElseThrow();
        return reglages.c1().occasions(actions, commitsDeSession,
                historique.racineCopieDeTravail(repertoire).orElse(repertoire));
    }

    /** Les occasions des contrôles qui portent sur les actions d'une session : C2, C4, C5, C6. */
    private List<Occasion> occasionsDe(List<Action> actions, List<CommitsDeSession.CommitDeSession> commits) {
        return Stream.of(reglages.c2().occasions(actions), reglages.c4().occasions(actions, commits),
                reglages.c5().occasions(actions), reglages.c6().occasions(actions)).flatMap(List::stream).toList();
    }

    /** RG-0013 : l'écart d'une session reçoit son projet, l'identifiant et le titre affiché de la session. */
    private static Occasion situee(Occasion occasion, Optional<Projet> projet, JournalSession journal) {
        return new Occasion(occasion.controle(), occasion.date(), occasion.verdict(), occasion.ecart()
                .map(ecart -> ecart.dans(projet, new Ecart.SessionCitee(journal.id(), journal.titreAffiche()))));
    }
}
