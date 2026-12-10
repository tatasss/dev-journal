package dev.journal.domaine.recadrages;

import java.util.List;
import java.util.Optional;

/**
 * RG-0010 : ce qui précède un recadrage ou une interruption dans sa session : la dernière réponse de Claude, et les
 * outils appelés depuis le prompt humain précédent ({@code nombreOutils} : leur nombre avant limite).
 */
public record Contexte(Optional<String> reponse, List<Signal.Outil> outils, int nombreOutils) {

    public Contexte {
        outils = List.copyOf(outils);
    }

    /** Le contexte de l'entrée de {@code journal} à cette position ; {@code limiteOutils} : outils cités au plus. */
    public static Contexte de(JournalSession journal, Position position, int limiteOutils) {
        List<Echange> avant = echangesAvant(journal.echanges(), position).reversed();
        Optional<String> reponse = avant.stream().filter(Echange.Reponse.class::isInstance)
                .map(Echange.Reponse.class::cast).map(Echange.Reponse::texte).findFirst();
        List<Signal.Outil> outils = avant.stream().takeWhile(echange -> !(echange instanceof Echange.Prompt))
                .filter(Echange.AppelOutil.class::isInstance).map(Echange.AppelOutil.class::cast)
                .map(appel -> new Signal.Outil(appel.nom(), appel.cible())).toList().reversed();
        // Q-T4 : au-delà de la limite, les derniers outils, les plus proches de l'occurrence.
        List<Signal.Outil> gardes = outils.subList(Math.max(0, outils.size() - limiteOutils), outils.size());
        return new Contexte(reponse, gardes, outils.size());
    }

    /** Les échanges qui précèdent celui de cette position ; tous si aucun n'y est. */
    private static List<Echange> echangesAvant(List<Echange> echanges, Position position) {
        return echanges.stream().takeWhile(echange -> !echange.position().equals(position)).toList();
    }
}
