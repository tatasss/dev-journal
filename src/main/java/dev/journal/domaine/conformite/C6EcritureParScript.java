package dev.journal.domaine.conformite;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** RG-0011 : C6, un fichier se modifie avec l'outil d'édition ou d'écriture, jamais par script. */
public final class C6EcritureParScript {

    public static final C6EcritureParScript PAR_DEFAUT = new C6EcritureParScript();

    private static final Set<String> OUTILS_D_ECRITURE = Set.of("Edit", "Write");

    private C6EcritureParScript() {
    }

    /**
     * Un appel de l'outil d'édition ou d'écriture est une occasion respectée, quel que soit son résultat ; une
     * commande dont Claude Code relève des fichiers modifiés est un écart.
     */
    public List<Occasion> occasions(List<Action> actions) {
        return actions.stream()
                .flatMap(action -> occasion(action).stream())
                .toList();
    }

    private static Optional<Occasion> occasion(Action action) {
        if (OUTILS_D_ECRITURE.contains(action.appel().nom())) {
            return Optional.of(new Occasion(Controle.C6, action.date(), Verdict.RESPECT));
        }
        if (!action.detail().fichiersModifies().isEmpty()) {
            return Optional.of(new Occasion(Controle.C6, action.date(), Verdict.ECART));
        }
        return Optional.empty();
    }
}
