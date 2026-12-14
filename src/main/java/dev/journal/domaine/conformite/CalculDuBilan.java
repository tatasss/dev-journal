package dev.journal.domaine.conformite;

import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Periode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    /** Le bilan des sessions examinées ; les commits du dépôt de chaque projet qui en a un. */
    public Bilan bilan(List<SessionExaminee> sessions, Map<Projet, List<CommitDuDepot>> depots,
                       Optional<Instant> plusAncienPrompt, int fichiersIllisibles) {
        List<Occasion> occasions = new ArrayList<>();
        for (SessionExaminee session : sessions) {
            occasionsDe(session).stream().filter(occasion -> periode.contient(occasion.date()))
                    .map(occasion -> situee(occasion, session)).forEach(occasions::add);
        }
        return new Bilan(periode, occasions);
    }

    /** RG-0001 : les occasions d'une session, avant le filtre de période. */
    private List<Occasion> occasionsDe(SessionExaminee session) {
        List<Occasion> occasions = new ArrayList<>(controles.c5().occasions(session.actions()));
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
