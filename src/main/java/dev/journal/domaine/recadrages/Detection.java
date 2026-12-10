package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.List;

/** Une session → ses occurrences (RG-0002 à RG-0005, RG-0014). */
public final class Detection {

    private final Marqueurs marqueurs;

    public Detection(Marqueurs marqueurs) {
        this.marqueurs = marqueurs;
    }

    /** Les occurrences du journal, dans l'ordre du fichier, sans les entrées recopiées d'une autre session (RG-0007). */
    public List<Occurrence> occurrences(JournalSession journal, Reprises reprises) {
        List<Occurrence> occurrences = new ArrayList<>();
        List<Echange.Prompt> prompts = journal.prompts();
        // RG-0002 : une session qui recopie continue la conversation d'origine ; son premier prompt n'est pas exclu.
        int premierExamine = reprises.recopie(journal) ? 0 : Math.min(1, prompts.size());
        for (Echange.Prompt prompt : prompts.subList(premierExamine, prompts.size())) {
            if (!reprises.propre(journal, prompt)) {
                continue; // RG-0007 : relevé dans sa session d'origine seulement.
            }
            List<String> trouves = marqueurs.trouves(prompt.texte());
            if (!trouves.isEmpty()) {
                occurrences.add(new Occurrence(Categorie.TEXTE, journal.id(), prompt.horodatage(), prompt.position(),
                        new Signal.Recadrage(prompt.texte(), trouves)));
            }
        }
        return occurrences;
    }
}
