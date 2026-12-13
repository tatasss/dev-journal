package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Periode;
import java.util.List;

/** Contenu calculé du bilan de conformité, indépendant de son format (RG-0014). */
public record Bilan(Periode periode, List<Occasion> occasions) {

    public Bilan {
        occasions = List.copyOf(occasions);
    }

    /** Les occasions d'un contrôle. */
    public List<Occasion> occasions(Controle controle) {
        return occasions.stream().filter(occasion -> occasion.controle() == controle).toList();
    }
}
