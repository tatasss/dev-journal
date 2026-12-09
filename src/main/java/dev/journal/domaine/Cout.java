package dev.journal.domaine;

import java.math.BigDecimal;

/** Coût indicatif d'une session pour une semaine, en équivalent tarif API (RG-0006). */
public sealed interface Cout {

    /** Dernier coût cumulé enregistré par Claude Code, en dollars. */
    record Connu(BigDecimal montant) implements Cout {
    }

    /** La session n'a enregistré aucun coût. */
    record NonDisponible() implements Cout {
    }

    /** Session à cheval : son coût cumulé ne peut pas être réparti entre les semaines. */
    record NonRepartissable() implements Cout {
    }
}
