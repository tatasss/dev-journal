package dev.journal.domaine.recadrages;

import java.util.ArrayList;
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
        List<Echange> echanges = journal.echanges();
        int index = 0;
        while (index < echanges.size() && !echanges.get(index).position().equals(position)) {
            index++;
        }
        Optional<String> reponse = Optional.empty();
        for (int i = index - 1; i >= 0 && reponse.isEmpty(); i--) {
            if (echanges.get(i) instanceof Echange.Reponse precedente) {
                reponse = Optional.of(precedente.texte());
            }
        }
        List<Signal.Outil> outils = new ArrayList<>();
        for (int i = index - 1; i >= 0 && !(echanges.get(i) instanceof Echange.Prompt); i--) {
            if (echanges.get(i) instanceof Echange.AppelOutil appel) {
                outils.addFirst(new Signal.Outil(appel.nom(), appel.cible()));
            }
        }
        // Q-T4 : au-delà de la limite, les derniers outils, les plus proches de l'occurrence.
        List<Signal.Outil> gardes = outils.subList(Math.max(0, outils.size() - limiteOutils), outils.size());
        return new Contexte(reponse, gardes, outils.size());
    }
}
