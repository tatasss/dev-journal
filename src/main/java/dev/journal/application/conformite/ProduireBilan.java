package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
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
import dev.journal.domaine.conformite.C2CommitSurRouge;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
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

    public ProduireBilan(Clock horloge, ReglageReset reglage, SourceConformite source, RattachementProjet rattachement,
                         MiseEnFormeBilan miseEnForme, DepotReleves depot, Period conservation,
                         ReglagesConformite reglages) {
        this.reglages = reglages;
        this.horloge = horloge;
        this.reglage = reglage;
        this.source = source;
        this.rattachement = rattachement;
        this.miseEnForme = miseEnForme;
        this.depot = depot;
        this.conservation = conservation;
    }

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
        for (JournalSession journal : sessions.journaux()) {
            Optional<Projet> projet = sessions.projet(journal);
            List<Action> deLaSession = actions.de(conformite.get(journal));
            occasionsDe(deLaSession).stream()
                    .filter(occasion -> portee.appliquee(occasion.controle(), projet))
                    .filter(occasion -> periode.contient(occasion.date()))
                    .map(occasion -> situee(occasion, projet, journal)).forEach(occasions::add);
            if (portee.appliquee(Controle.C2, projet)) {
                C2CommitSurRouge.PAR_DEFAUT.analyser(deLaSession).commitsSansLancement().stream()
                        .filter(periode::contient).forEach(commitsSansLancement::add);
            }
        }
        // RG-0016 : lignes ignorées des sessions analysées seulement ; fichiers illisibles, tous confondus.
        return new Bilan(periode, sessions.journaux().size(), sessions.projets().size(), sessions.plusAncienPrompt(),
                sessions.journaux().stream().mapToInt(JournalSession::lignesIgnorees).sum(),
                lecture.fichiersIllisibles(), portee, occasions, reglages.ecartsMax(), commitsSansLancement);
    }

    /** Les occasions des contrôles qui portent sur les actions d'une session : C2, C4, C5, C6. */
    private List<Occasion> occasionsDe(List<Action> actions) {
        return Stream.of(C2CommitSurRouge.PAR_DEFAUT.occasions(actions), reglages.c4().occasions(actions),
                reglages.c5().occasions(actions), reglages.c6().occasions(actions)).flatMap(List::stream).toList();
    }

    /** RG-0013 : l'écart d'une session reçoit son projet, l'identifiant et le titre affiché de la session. */
    private static Occasion situee(Occasion occasion, Optional<Projet> projet, JournalSession journal) {
        return new Occasion(occasion.controle(), occasion.date(), occasion.verdict(), occasion.ecart()
                .map(ecart -> ecart.dans(projet, new Ecart.SessionCitee(journal.id(), journal.titreAffiche()))));
    }
}
