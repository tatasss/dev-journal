package dev.journal.domaine.recadrages;

import java.util.List;

/** RG-0011 : les réglages en vigueur, que le mode d'emploi rappelle ; les limites servent aussi aux extraits. */
public record ReglesDuReleve(List<String> marqueurs, InstructionsRepetees.Seuils seuils, LimitesExtrait limites) {

    public static final ReglesDuReleve PAR_DEFAUT = new ReglesDuReleve(Marqueurs.PAR_DEFAUT,
            InstructionsRepetees.Seuils.PAR_DEFAUT, LimitesExtrait.PAR_DEFAUT);

    public ReglesDuReleve {
        marqueurs = List.copyOf(marqueurs);
    }
}
