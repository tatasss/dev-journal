package dev.journal.domaine.recadrages;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RG-0009 : regroupe les traces en motifs, selon une clé propre à chaque catégorie. */
public final class Regroupement {

    private Regroupement() {
    }

    public static List<Motif> motifs(List<Occurrence> occurrences, List<InstructionsRepetees.Groupe> groupes,
                                     List<RevertDuProjet> reverts) {
        Map<String, List<Trace>> parCle = new LinkedHashMap<>();
        Map<String, Categorie> categories = new LinkedHashMap<>();
        for (Occurrence occurrence : occurrences) {
            String cle = occurrence.categorie() + " · " + cle(occurrence);
            parCle.computeIfAbsent(cle, inutile -> new ArrayList<>()).add(occurrence);
            categories.put(cle, occurrence.categorie());
        }
        List<Motif> motifs = new ArrayList<>();
        parCle.forEach((cle, traces) -> motifs.add(new Motif(categories.get(cle), cle, traces)));
        return motifs;
    }

    private static String cle(Occurrence occurrence) {
        return switch (occurrence.signal()) {
            case Signal.Refus refus -> "hook " + refus.refus().hook().orElse("inconnu");
            default -> occurrence.position().fichier() + ":" + occurrence.position().ligne();
        };
    }
}
