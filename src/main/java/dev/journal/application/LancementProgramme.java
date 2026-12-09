package dev.journal.application;

import dev.journal.application.port.DepotRapports;
import dev.journal.application.port.JournalEchecs;
import dev.journal.domaine.Projet;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.Session;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** RG-0012 : ce que lance la tâche planifiée, produire et rattraper les rapports de tous les projets actifs. */
public final class LancementProgramme {

    private final Clock horloge;
    private final ReglageReset reglage;
    private final RattachementProjet rattachement;
    private final ProduireRapport produireRapport;
    private final DepotRapports depot;
    private final Period conservation;
    private final JournalEchecs journal;

    public LancementProgramme(Clock horloge, ReglageReset reglage, RattachementProjet rattachement,
                              ProduireRapport produireRapport, DepotRapports depot, Period conservation,
                              JournalEchecs journal) {
        this.horloge = horloge;
        this.reglage = reglage;
        this.rattachement = rattachement;
        this.produireRapport = produireRapport;
        this.depot = depot;
        this.conservation = conservation;
        this.journal = journal;
    }

    /** Produit les rapports manquants et les rend, du plus ancien au plus récent. */
    public Lancement lancer() {
        Map<Projet, List<Session>> sessionsParProjet = rattachement.sessionsParProjet();
        List<RapportProduit> produits = new ArrayList<>();
        List<EchecProduction> echecs = new ArrayList<>();
        for (Semaine semaine : semainesCandidates(sessionsParProjet)) {
            LocalDate dateFin = semaine.fin().toLocalDate();
            sessionsParProjet.forEach((projet, sessions) -> {
                boolean actif = sessions.stream().anyMatch(session -> session.faitPartieDe(semaine));
                if (actif && !depot.lister(projet).contains(dateFin)) {
                    try {
                        produits.add(produireRapport.produire(projet, dateFin));
                    } catch (RuntimeException echec) {
                        // RG-0012 : un rapport en échec n'arrête pas les suivants (rapportHebdo-TECH-15, D-0018).
                        EchecProduction echecProduction = new EchecProduction(projet, dateFin, echec.getMessage());
                        journal.consigner(horloge.instant(), echecProduction);
                        echecs.add(echecProduction);
                    }
                }
            });
        }
        return new Lancement(produits, echecs);
    }

    /** Semaines complètes, de celle du plus ancien prompt à la dernière, dans l'ordre chronologique. */
    private List<Semaine> semainesCandidates(Map<Projet, List<Session>> sessionsParProjet) {
        Optional<Instant> plusAncien = sessionsParProjet.values().stream()
                .flatMap(List::stream)
                .flatMap(session -> session.prompts().stream())
                .map(PromptHumain::horodatage)
                .min(Comparator.naturalOrder());
        if (plusAncien.isEmpty()) {
            return List.of();
        }
        // Une semaine antérieure à la limite de conservation serait supprimée au rapport suivant (RG-0011).
        LocalDate limite = LocalDate.now(horloge).minus(conservation);
        List<Semaine> semaines = new ArrayList<>();
        for (Semaine semaine = Semaine.derniereComplete(horloge.instant(), reglage, horloge.getZone());
                semaine.fin().toInstant().isAfter(plusAncien.get())
                        && !semaine.fin().toLocalDate().isBefore(limite);
                semaine = Semaine.seTerminantLe(semaine.fin().toLocalDate().minusWeeks(1), reglage,
                        horloge.getZone())) {
            semaines.add(semaine);
        }
        return semaines.reversed();
    }
}
