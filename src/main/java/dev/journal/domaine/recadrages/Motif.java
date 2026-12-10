package dev.journal.domaine.recadrages;

import java.util.List;

/** RG-0009 : des traces d'une même catégorie regroupées sous une même clé. */
public record Motif(Categorie categorie, String cle, List<Trace> traces) {

    public Motif {
        traces = List.copyOf(traces);
    }
}
