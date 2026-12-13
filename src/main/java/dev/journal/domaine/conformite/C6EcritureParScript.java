package dev.journal.domaine.conformite;

import java.util.List;
import java.util.Set;

/** RG-0011 : C6, un fichier se modifie avec l'outil d'édition ou d'écriture, jamais par script. */
public final class C6EcritureParScript {

    public static final C6EcritureParScript PAR_DEFAUT = new C6EcritureParScript();

    private static final Set<String> OUTILS_D_ECRITURE = Set.of("Edit", "Write");

    private C6EcritureParScript() {
    }

    /** Un appel de l'outil d'édition ou d'écriture est une occasion respectée, quel que soit son résultat. */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .filter(action -> OUTILS_D_ECRITURE.contains(action.appel().nom()))
                .map(action -> new Occasion(Controle.C6, action.date(), Verdict.RESPECT))
                .toList();
    }
}
