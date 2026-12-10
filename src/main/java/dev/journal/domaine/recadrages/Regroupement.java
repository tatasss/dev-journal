package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RG-0009 : regroupe les traces en motifs, selon une clé propre à chaque catégorie. */
public final class Regroupement {

    private static final String INCONNU = "inconnu";

    private Regroupement() {
    }

    public static List<Motif> motifs(List<Occurrence> occurrences, List<InstructionsRepetees.Groupe> groupes,
                                     List<RevertDuProjet> reverts) {
        // Une même clé peut servir dans deux catégories : les traces sont regroupées par catégorie, puis par clé.
        Map<Categorie, Map<String, List<Trace>>> parCle = new LinkedHashMap<>();
        for (Occurrence occurrence : occurrences) {
            parCle.computeIfAbsent(occurrence.categorie(), inutile -> new LinkedHashMap<>())
                    .computeIfAbsent(cle(occurrence), inutile -> new ArrayList<>()).add(occurrence);
        }
        List<Motif> motifs = new ArrayList<>();
        parCle.forEach((categorie, parCleDeLaCategorie) -> parCleDeLaCategorie.forEach((cle, traces) ->
                motifs.add(new Motif(categorie, cle, traces))));
        for (InstructionsRepetees.Groupe groupe : groupes) {
            Position premier = groupe.prompts().getFirst().prompt().position();
            motifs.add(new Motif(Categorie.INSTRUCTION_REPETEE, premier.fichier() + ":" + premier.ligne(),
                    List.copyOf(groupe.prompts())));
        }
        for (RevertDuProjet revert : reverts) {
            motifs.add(new Motif(Categorie.REVERT, revert.revert().commit().hash(), List.of(revert)));
        }
        return motifs;
    }

    private static String cle(Occurrence occurrence) {
        return switch (occurrence.signal()) {
            case Signal.Refus refus -> cle(refus);
            case Signal.CommandeEnEchec echec -> echec.programme();
            case Signal.ErreurOutil erreur -> erreur.outil().map(Signal.Outil::nom).orElse(INCONNU) + " · "
                    + erreur.message().lines().filter(ligne -> !ligne.isBlank()).findFirst().orElse("").strip();
            default -> occurrence.position().fichier() + ":" + occurrence.position().ligne();
        };
    }

    /** Refus : même origine et même raison (hook, catégorie du classifieur ; outil pour l'utilisateur). */
    private static String cle(Signal.Refus signal) {
        Resultat.Refus refus = signal.refus();
        return switch (refus.origine()) {
            case HOOK -> "hook " + refus.hook().orElse(INCONNU);
            case CLASSIFIEUR -> "classifieur " + refus.categorie().orElse(INCONNU);
            case VERIFICATION_SECURITE -> "vérification de sécurité";
            case UTILISATEUR -> "utilisateur " + signal.outil().map(Signal.Outil::nom).orElse(INCONNU);
        };
    }
}
