package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        occurrences.addAll(interruptions(journal, reprises));
        return occurrences;
    }

    /** RG-0003 : les interruptions, avec l'outil en cours ; une commande interrompue n'est relevée qu'une fois. */
    private static List<Occurrence> interruptions(JournalSession journal, Reprises reprises) {
        List<Occurrence> occurrences = new ArrayList<>();
        Map<String, Echange.AppelOutil> appels = new HashMap<>();
        Optional<Echange.AppelOutil> enCours = Optional.empty();
        boolean commandeInterrompueJusteAvant = false;
        for (Echange echange : journal.echanges()) {
            boolean commandeInterrompue = false;
            switch (echange) {
                case Echange.AppelOutil appel -> {
                    appels.put(appel.id(), appel);
                    enCours = Optional.of(appel);
                }
                case Echange.ResultatOutil resultat when resultat.resultat() instanceof Resultat.Interrompu -> {
                    commandeInterrompue = true;
                    if (reprises.propre(journal, resultat)) {
                        occurrences.add(interruption(journal, resultat, Optional.ofNullable(appels.get(resultat.idAppel()))));
                    }
                }
                case Echange.ResultatOutil resultat -> {
                    String id = resultat.idAppel();
                    enCours = enCours.filter(appel -> !appel.id().equals(id));
                }
                case Echange.Interruption interruption -> {
                    if (!commandeInterrompueJusteAvant && reprises.propre(journal, interruption)) {
                        occurrences.add(interruption(journal, interruption, enCours));
                    }
                }
                default -> {
                    // Les autres échanges ne changent pas l'outil en cours.
                }
            }
            commandeInterrompueJusteAvant = commandeInterrompue;
        }
        return occurrences;
    }

    private static Occurrence interruption(JournalSession journal, Echange echange, Optional<Echange.AppelOutil> outil) {
        return new Occurrence(Categorie.INTERRUPTION, journal.id(), echange.horodatage(), echange.position(),
                new Signal.Interruption(outil.map(appel -> new Signal.Outil(appel.nom(), appel.cible())),
                        Optional.empty()));
    }
}
