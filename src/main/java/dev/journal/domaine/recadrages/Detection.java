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
        Interruptions interruptions = Interruptions.de(journal, reprises);
        List<Occurrence> occurrences = new ArrayList<>(recadrages(journal, reprises, interruptions.rattaches));
        occurrences.addAll(interruptions.occurrences);
        occurrences.addAll(resultatsOutils(journal, reprises));
        return occurrences;
    }

    /**
     * RG-0002 : les prompts qui contiennent un marqueur, hors premier prompt d'une session qui ne recopie rien. Une
     * session qui recopie continue la conversation d'origine : son premier prompt n'est pas exclu.
     */
    private List<Occurrence> recadrages(JournalSession journal, Reprises reprises, Set<Echange.Prompt> rattaches) {
        List<Echange.Prompt> prompts = journal.prompts();
        int premierExamine = reprises.recopie(journal) ? 0 : Math.min(1, prompts.size());
        // RG-0007 : relevé dans sa session d'origine seulement ; RG-0003 : un prompt rattaché l'est avec son interruption.
        return prompts.subList(premierExamine, prompts.size()).stream()
                .filter(prompt -> reprises.propre(journal, prompt) && !rattaches.contains(prompt))
                .flatMap(prompt -> recadrage(journal, prompt).stream())
                .toList();
    }

    private Optional<Occurrence> recadrage(JournalSession journal, Echange.Prompt prompt) {
        List<String> trouves = marqueurs.trouves(prompt.texte());
        return trouves.isEmpty() ? Optional.empty() : Optional.of(occurrence(Categorie.TEXTE, journal, prompt,
                new Signal.Recadrage(prompt.texte(), trouves)));
    }

    /** RG-0004, RG-0005, RG-0014 : refus, erreurs d'outils et commandes en échec, avec l'appel concerné. */
    private static List<Occurrence> resultatsOutils(JournalSession journal, Reprises reprises) {
        List<Occurrence> occurrences = new ArrayList<>();
        Map<String, Echange.AppelOutil> appels = new HashMap<>();
        for (Echange echange : journal.echanges()) {
            if (echange instanceof Echange.AppelOutil appel) {
                appels.put(appel.id(), appel);
            } else if (echange instanceof Echange.ResultatOutil resultat && reprises.propre(journal, resultat)) {
                resultatOutil(journal, resultat, outil(appels.get(resultat.idAppel()))).ifPresent(occurrences::add);
            }
        }
        return occurrences;
    }

    private static Optional<Occurrence> resultatOutil(JournalSession journal, Echange.ResultatOutil resultat,
                                                      Optional<Signal.Outil> outil) {
        return switch (resultat.resultat()) {
            case Resultat.Refus refus ->
                    Optional.of(occurrence(Categorie.REFUS, journal, resultat, new Signal.Refus(refus, outil)));
            case Resultat.Erreur erreur -> Optional.of(occurrence(Categorie.ERREUR_OUTIL, journal, resultat,
                    new Signal.ErreurOutil(outil, erreur.message())));
            case Resultat.EchecCommande echec ->
                    Optional.of(occurrence(Categorie.COMMANDE_EN_ECHEC, journal, resultat, commandeEnEchec(outil, echec)));
            // Réussi : rien à relever ; interrompu : relevé avec les interruptions.
            case Resultat.Reussi _, Resultat.Interrompu _ -> Optional.empty();
        };
    }

    /** RG-0014 : la commande, le programme qui sert à regrouper, le code et la première ligne de sortie. */
    private static Signal.CommandeEnEchec commandeEnEchec(Optional<Signal.Outil> outil, Resultat.EchecCommande echec) {
        Optional<String> commande = outil.flatMap(Signal.Outil::cible);
        return new Signal.CommandeEnEchec(commande, commande.map(Programme::de).orElse(Programme.INCONNU),
                echec.code(), echec.premiereLigne());
    }

    private static Optional<Signal.Outil> outil(Echange.AppelOutil appel) {
        return Optional.ofNullable(appel).map(connu -> new Signal.Outil(connu.nom(), connu.cible()));
    }

    private static Occurrence occurrence(Categorie categorie, JournalSession journal, Echange echange, Signal signal) {
        return new Occurrence(categorie, journal.id(), echange.horodatage(), echange.position(), signal);
    }

    /**
     * RG-0003 : les interruptions, suivies le long des échanges, avec l'outil en cours ; une commande interrompue
     * n'est relevée qu'une fois ; le prompt qui suit une interruption lui est rattaché.
     */
    private static final class Interruptions {

        private final JournalSession journal;
        private final Reprises reprises;
        private final List<Occurrence> occurrences = new ArrayList<>();
        private final Set<Echange.Prompt> rattaches = new HashSet<>();
        private final Map<String, Echange.AppelOutil> appels = new HashMap<>();
        private Optional<Echange.AppelOutil> enCours = Optional.empty();
        private boolean commandeInterrompueJusteAvant;
        /** Indice de la dernière interruption qui attend son prompt rattaché ; -1 sans. */
        private int sansPrompt = -1;

        private Interruptions(JournalSession journal, Reprises reprises) {
            this.journal = journal;
            this.reprises = reprises;
        }

        static Interruptions de(JournalSession journal, Reprises reprises) {
            Interruptions suivi = new Interruptions(journal, reprises);
            journal.echanges().forEach(suivi::suivre);
            return suivi;
        }

        private void suivre(Echange echange) {
            int avant = occurrences.size();
            commandeInterrompueJusteAvant = lire(echange);
            if (occurrences.size() > avant) {
                sansPrompt = occurrences.size() - 1; // une interruption plus récente prend le prompt suivant
            } else if (echange instanceof Echange.Prompt prompt && sansPrompt >= 0) {
                rattacher(prompt);
            }
        }

        /** Lit l'échange ; vrai s'il est le résultat d'une commande interrompue. */
        private boolean lire(Echange echange) {
            return switch (echange) {
                case Echange.AppelOutil appel -> {
                    appels.put(appel.id(), appel);
                    enCours = Optional.of(appel);
                    yield false;
                }
                case Echange.ResultatOutil resultat when resultat.resultat() instanceof Resultat.Interrompu -> {
                    if (reprises.propre(journal, resultat)) {
                        ajouter(resultat, Optional.ofNullable(appels.get(resultat.idAppel())));
                    }
                    yield true;
                }
                case Echange.ResultatOutil resultat -> {
                    enCours = enCours.filter(appel -> !appel.id().equals(resultat.idAppel()));
                    yield false;
                }
                case Echange.Interruption interruption -> {
                    if (!commandeInterrompueJusteAvant && reprises.propre(journal, interruption)) {
                        ajouter(interruption, enCours);
                    }
                    yield false;
                }
                // Les autres échanges ne changent pas l'outil en cours.
                case Echange.Prompt _, Echange.Reponse _ -> false;
            };
        }

        private void ajouter(Echange echange, Optional<Echange.AppelOutil> appel) {
            occurrences.add(occurrence(Categorie.INTERRUPTION, journal, echange,
                    new Signal.Interruption(appel.flatMap(Detection::outil), Optional.empty())));
        }

        private void rattacher(Echange.Prompt prompt) {
            Occurrence occurrence = occurrences.get(sansPrompt);
            Signal.Interruption signal = (Signal.Interruption) occurrence.signal();
            occurrences.set(sansPrompt, new Occurrence(occurrence.categorie(), occurrence.session(),
                    occurrence.horodatage(), occurrence.position(),
                    new Signal.Interruption(signal.outil(), Optional.of(prompt.texte()))));
            rattaches.add(prompt);
            sansPrompt = -1;
        }
    }
}
