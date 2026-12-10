package dev.journal.domaine.recadrages;

import java.util.List;
import java.util.Optional;

/** RG-0010 : ce qui précède un recadrage ou une interruption dans sa session. */
public record Contexte(Optional<String> reponse) {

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
        return new Contexte(reponse);
    }
}
