package dev.journal.domaine.conformite;

import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Periode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * D-0029 : calcule le bilan à partir des sessions examinées et des commits des dépôts, sans port : le catalogue des
 * contrôles (ce que chacun reçoit), la portée et la période.
 */
public final class CalculDuBilan {

    private final Periode periode;
    private final Portee portee;
    private final ReglagesDesControles controles;
    private final int ecartsMax;

    public CalculDuBilan(Periode periode, Portee portee, ReglagesDesControles controles, int ecartsMax) {
        this.periode = periode;
        this.portee = portee;
        this.controles = controles;
        this.ecartsMax = ecartsMax;
    }

    /** Les commits du dépôt d'un projet servent à C1 et C4 (commits de session) et à C3. */
    public boolean demandeLesCommits(Optional<Projet> projet) {
        return Stream.of(Controle.C1, Controle.C3, Controle.C4)
                .anyMatch(controle -> portee.appliquee(controle, projet));
    }

    /** RG-0006 : la racine de la copie de travail sert à C1, qui y rapporte les chemins modifiés. */
    public boolean demandeLaRacine(Optional<Projet> projet) {
        return portee.appliquee(Controle.C1, projet);
    }

    /** Le bilan des sessions examinées ; les commits du dépôt de chaque projet qui en a un. */
    public Bilan bilan(List<SessionExaminee> sessions, Map<Projet, List<CommitDuDepot>> depots,
                       Optional<Instant> plusAncienPrompt, int fichiersIllisibles) {
        List<Occasion> occasions = new ArrayList<>();
        List<Instant> commitsSansLancement = new ArrayList<>();
        for (SessionExaminee session : sessions) {
            occasionsDe(session).stream()
                    .filter(occasion -> portee.appliquee(occasion.controle(), session.projet()))
                    .filter(occasion -> periode.contient(occasion.date()))
                    .map(occasion -> situee(occasion, session)).forEach(occasions::add);
            if (portee.appliquee(Controle.C2, session.projet())) {
                controles.c2().analyser(session.actions()).commitsSansLancement().stream()
                        .filter(periode::contient).forEach(commitsSansLancement::add);
            }
        }
        occasions.addAll(occasionsDeC3(sessions, depots));
        // RG-0001 : sessions et projets analysés ; RG-0016 : lignes ignorées des sessions analysées seulement.
        return new Bilan(periode, sessions.size(), (int) projets(sessions).count(), plusAncienPrompt,
                sessions.stream().mapToInt(SessionExaminee::lignesIgnorees).sum(), fichiersIllisibles, portee,
                occasions, ecartsMax, commitsSansLancement, controles);
    }

    private static Stream<Projet> projets(List<SessionExaminee> sessions) {
        return sessions.stream().map(SessionExaminee::projet).flatMap(Optional::stream).distinct();
    }

    /**
     * RG-0008 : les commits du dépôt de chaque projet analysé où C3 s'applique, datés de leur date d'auteur ; l'écart
     * reçoit le projet.
     */
    private List<Occasion> occasionsDeC3(List<SessionExaminee> sessions, Map<Projet, List<CommitDuDepot>> depots) {
        // RG-0012 : un commit n'est lu qu'une fois quand deux projets ont le même dépôt ; ordre des projets stable.
        Set<String> dejaLus = new HashSet<>();
        return projets(sessions).filter(projet -> portee.appliquee(Controle.C3, Optional.of(projet)))
                .sorted(Comparator.comparing(projet -> projet.chemin().toString()))
                .flatMap(projet -> controles.c3().occasions(depots.getOrDefault(projet, List.of()).stream()
                                .filter(commit -> dejaLus.add(commit.hash())).toList()).stream()
                        .filter(occasion -> periode.contient(occasion.date()))
                        .map(occasion -> new Occasion(occasion.controle(), occasion.date(), occasion.verdict(),
                                occasion.ecart().map(ecart -> ecart.duProjet(projet)))))
                .toList();
    }

    /** RG-0001, RG-0002 : les occasions d'une session, avant les filtres de portée et de période. */
    private List<Occasion> occasionsDe(SessionExaminee session) {
        List<Occasion> occasions = new ArrayList<>(controles.c2().occasions(session.actions()));
        occasions.addAll(controles.c4().occasions(session.actions(), session.commitsDeSession()));
        occasions.addAll(controles.c5().occasions(session.actions()));
        occasions.addAll(controles.c6().occasions(session.actions()));
        if (portee.appliquee(Controle.C1, session.projet())) {
            occasions.addAll(controles.c1().occasions(session.actions(), session.commitsDeSession(),
                    session.racine().orElseThrow()));
        }
        return occasions;
    }

    /** RG-0013 : l'écart d'une session reçoit son projet et la session citée. */
    private static Occasion situee(Occasion occasion, SessionExaminee session) {
        return new Occasion(occasion.controle(), occasion.date(), occasion.verdict(),
                occasion.ecart().map(ecart -> ecart.dans(session.projet(), session.session())));
    }
}
