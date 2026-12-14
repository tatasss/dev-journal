package dev.journal.domaine.conformite;

/** Les six contrôles avec leurs réglages en vigueur, dans l'ordre du bilan (conformite-RG-0014 : mode d'emploi). */
public record ReglagesDesControles(C1RougeAvantVert c1, C2CommitSurRouge c2, C3FormatDuMessage c3,
                                   C4BranchePrincipale c4, C5GitAddGlobal c5, C6EcritureParScript c6) {

    /** Les réglages par défaut de chaque contrôle. */
    public static final ReglagesDesControles PAR_DEFAUT = new ReglagesDesControles(C1RougeAvantVert.PAR_DEFAUT,
            C2CommitSurRouge.PAR_DEFAUT, C3FormatDuMessage.PAR_DEFAUT, C4BranchePrincipale.PAR_DEFAUT,
            C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT);

    /** Les mêmes réglages, C1 remplacé. */
    public ReglagesDesControles avec(C1RougeAvantVert leC1) {
        return new ReglagesDesControles(leC1, c2, c3, c4, c5, c6);
    }

    /** Les mêmes réglages, C2 remplacé. */
    public ReglagesDesControles avec(C2CommitSurRouge leC2) {
        return new ReglagesDesControles(c1, leC2, c3, c4, c5, c6);
    }

    /** Les mêmes réglages, C3 remplacé. */
    public ReglagesDesControles avec(C3FormatDuMessage leC3) {
        return new ReglagesDesControles(c1, c2, leC3, c4, c5, c6);
    }

    /** Les mêmes réglages, C4 remplacé. */
    public ReglagesDesControles avec(C4BranchePrincipale leC4) {
        return new ReglagesDesControles(c1, c2, c3, leC4, c5, c6);
    }

    /** Les mêmes réglages, C5 remplacé. */
    public ReglagesDesControles avec(C5GitAddGlobal leC5) {
        return new ReglagesDesControles(c1, c2, c3, c4, leC5, c6);
    }

    /** Les mêmes réglages, C6 remplacé. */
    public ReglagesDesControles avec(C6EcritureParScript leC6) {
        return new ReglagesDesControles(c1, c2, c3, c4, c5, leC6);
    }
}
