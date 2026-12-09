package dev.journal.application;

import dev.journal.application.port.DepotRapports;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.time.Clock;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/** RG-0012 : ce que lance la tâche planifiée, produire et rattraper les rapports de tous les projets actifs. */
public final class LancementProgramme {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final RattachementProjet rattachement;
    private final ProduireRapport produireRapport;
    private final DepotRapports depot;
    private final Period conservation;

    public LancementProgramme(Clock horloge, ReglageReset reglage, RattachementProjet rattachement,
                              ProduireRapport produireRapport, DepotRapports depot, Period conservation) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.rattachement = rattachement;
        this.produireRapport = produireRapport;
        this.depot = depot;
        this.conservation = conservation;
    }

    /** Produit les rapports manquants et les rend, du plus ancien au plus récent. */
    public List<RapportProduit> lancer() {
        Semaine semaine = Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone());
        List<RapportProduit> produits = new ArrayList<>();
        rattachement.sessionsParProjet().forEach((projet, sessions) -> {
            if (sessions.stream().anyMatch(session -> session.faitPartieDe(semaine))) {
                produits.add(produireRapport.produire(projet, semaine.fin().toLocalDate()));
            }
        });
        return produits;
    }
}
