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
import dev.journal.domaine.conformite.CalculDuBilan;
import dev.journal.domaine.conformite.CommitDuDepot;
import dev.journal.domaine.conformite.CommitsDeSession;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.conformite.SessionExaminee;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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

    /**
     * D-0029 : les sessions analysées de la période, examinées avec ce que git en dit (dépôt lu une fois par projet),
     * puis le bilan calculé par le domaine.
     */
    private Bilan bilan(Periode periode) {
        LectureConformite lecture = source.lire();
        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(
                lecture.journaux().stream().map(JournalConformite::journal).toList(), periode, rattachement);
        CalculDuBilan calcul = new CalculDuBilan(periode, portee(), reglages.controles(), reglages.ecartsMax());
        // RG-0012 : actions calculées sur toutes les sessions lues, pour écarter les appels recopiés.
        Actions actions = Actions.de(lecture.journaux());
        Map<JournalSession, JournalConformite> conformite = new IdentityHashMap<>();
        lecture.journaux().forEach(journal -> conformite.put(journal.journal(), journal));
        Map<Projet, Optional<List<CommitDuDepot>>> depots = new HashMap<>();
        List<SessionExaminee> examinees = sessions.journaux().stream()
                .map(journal -> examinee(journal, sessions.projet(journal), actions.de(conformite.get(journal)),
                        calcul, depots))
                .toList();
        Map<Projet, List<CommitDuDepot>> commitsDesDepots = new HashMap<>();
        depots.forEach((projet, commits) -> commits.ifPresent(liste -> commitsDesDepots.put(projet, liste)));
        return calcul.bilan(examinees, commitsDesDepots, sessions.plusAncienPrompt(), lecture.fichiersIllisibles());
    }

    /** Une session analysée, avec les commits du dépôt de son projet et sa racine, là où le calcul les demande. */
    private SessionExaminee examinee(JournalSession journal, Optional<Projet> projet, List<Action> actions,
                                     CalculDuBilan calcul, Map<Projet, Optional<List<CommitDuDepot>>> depots) {
        List<CommitsDeSession.CommitDeSession> commitsDeSession = projet.filter(leProjet ->
                        calcul.demandeLesCommits(Optional.of(leProjet)))
                .map(leProjet -> CommitsDeSession.de(actions, depots.computeIfAbsent(leProjet,
                        cle -> historique.commits(cle.chemin()))))
                .orElse(List.of());
        Optional<Path> racine = journal.repertoireLancement().filter(repertoire -> calcul.demandeLaRacine(projet))
                .map(repertoire -> historique.racineCopieDeTravail(repertoire).orElse(repertoire));
        return new SessionExaminee(projet, new Ecart.SessionCitee(journal.id(), journal.titreAffiche()), actions,
                commitsDeSession, racine, journal.lignesIgnorees());
    }
}
