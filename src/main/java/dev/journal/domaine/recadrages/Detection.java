package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Une session → ses occurrences (RG-0002 à RG-0005, RG-0014). */
public final class Detection {

    private final Marqueurs marqueurs;

    public Detection(Marqueurs marqueurs) {
        this.marqueurs = marqueurs;
    }

    /** Les occurrences du journal, dans l'ordre du fichier, sans les entrées recopiées d'une autre session (RG-0007). */
    public List<Occurrence> occurrences(JournalSession journal, Reprises reprises) {
        Set<Echange.Prompt> rattaches = new HashSet<>();
        List<Occurrence> interruptions = interruptions(journal, reprises, rattaches);
        List<Occurrence> occurrences = new ArrayList<>();
        List<Echange.Prompt> prompts = journal.prompts();
        // RG-0002 : une session qui recopie continue la conversation d'origine ; son premier prompt n'est pas exclu.
        int premierExamine = reprises.recopie(journal) ? 0 : Math.min(1, prompts.size());
        for (Echange.Prompt prompt : prompts.subList(premierExamine, prompts.size())) {
            if (!reprises.propre(journal, prompt)) {
                continue; // RG-0007 : relevé dans sa session d'origine seulement.
            }
            if (rattaches.contains(prompt)) {
                continue; // RG-0003 : déjà relevé avec son interruption.
            }
            List<String> trouves = marqueurs.trouves(prompt.texte());
            if (!trouves.isEmpty()) {
                occurrences.add(new Occurrence(Categorie.TEXTE, journal.id(), prompt.horodatage(), prompt.position(),
                        new Signal.Recadrage(prompt.texte(), trouves)));
            }
        }
        occurrences.addAll(interruptions);
        occurrences.addAll(resultatsOutils(journal, reprises));
        return occurrences;
    }

    /** RG-0004, RG-0005, RG-0014 : refus, erreurs d'outils et commandes en échec, avec l'appel concerné. */
    private static List<Occurrence> resultatsOutils(JournalSession journal, Reprises reprises) {
        List<Occurrence> occurrences = new ArrayList<>();
        Map<String, Echange.AppelOutil> appels = new HashMap<>();
        for (Echange echange : journal.echanges()) {
            if (echange instanceof Echange.AppelOutil appel) {
                appels.put(appel.id(), appel);
            } else if (echange instanceof Echange.ResultatOutil resultat && reprises.propre(journal, resultat)) {
                Optional<Signal.Outil> outil = outil(appels.get(resultat.idAppel()));
                switch (resultat.resultat()) {
                    case Resultat.Refus refus -> occurrences.add(new Occurrence(Categorie.REFUS, journal.id(),
                            resultat.horodatage(), resultat.position(), new Signal.Refus(refus, outil)));
                    case Resultat.Erreur erreur -> occurrences.add(new Occurrence(Categorie.ERREUR_OUTIL,
                            journal.id(), resultat.horodatage(), resultat.position(),
                            new Signal.ErreurOutil(outil, erreur.message())));
                    case Resultat.EchecCommande echecCommande -> {
                        Optional<String> commande = outil.flatMap(Signal.Outil::cible);
                        occurrences.add(new Occurrence(Categorie.COMMANDE_EN_ECHEC, journal.id(),
                                resultat.horodatage(), resultat.position(), new Signal.CommandeEnEchec(commande,
                                        commande.map(Programme::de).orElse(Programme.INCONNU), echecCommande.code(),
                                        echecCommande.premiereLigne())));
                    }
                    default -> {
                        // Réussi : rien à relever ; interrompu : relevé avec les interruptions.
                    }
                }
            }
        }
        return occurrences;
    }

    private static Optional<Signal.Outil> outil(Echange.AppelOutil appel) {
        return Optional.ofNullable(appel).map(connu -> new Signal.Outil(connu.nom(), connu.cible()));
    }

    /** RG-0003 : les interruptions, avec l'outil en cours ; une commande interrompue n'est relevée qu'une fois. */
    private static List<Occurrence> interruptions(JournalSession journal, Reprises reprises,
                                                  Set<Echange.Prompt> rattaches) {
        List<Occurrence> occurrences = new ArrayList<>();
        Map<String, Echange.AppelOutil> appels = new HashMap<>();
        Optional<Echange.AppelOutil> enCours = Optional.empty();
        boolean commandeInterrompueJusteAvant = false;
        int sansPrompt = -1; // indice de la dernière interruption qui attend son prompt rattaché
        for (Echange echange : journal.echanges()) {
            int avant = occurrences.size();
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
            if (occurrences.size() > avant) {
                sansPrompt = occurrences.size() - 1; // une interruption plus récente prend le prompt suivant
            } else if (echange instanceof Echange.Prompt prompt && sansPrompt >= 0) {
                Occurrence occurrence = occurrences.get(sansPrompt);
                Signal.Interruption signal = (Signal.Interruption) occurrence.signal();
                occurrences.set(sansPrompt, new Occurrence(occurrence.categorie(), occurrence.session(),
                        occurrence.horodatage(), occurrence.position(),
                        new Signal.Interruption(signal.outil(), Optional.of(prompt.texte()))));
                rattaches.add(prompt);
                sansPrompt = -1;
            }
        }
        return occurrences;
    }

    private static Occurrence interruption(JournalSession journal, Echange echange, Optional<Echange.AppelOutil> outil) {
        return new Occurrence(Categorie.INTERRUPTION, journal.id(), echange.horodatage(), echange.position(),
                new Signal.Interruption(outil.flatMap(Detection::outil), Optional.empty()));
    }
}
