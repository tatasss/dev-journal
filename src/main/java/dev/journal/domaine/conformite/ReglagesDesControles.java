package dev.journal.domaine.conformite;

/** conformite-RG-0014 : les six contrôles avec leurs réglages en vigueur, pour le mode d'emploi du bilan. */
public record ReglagesDesControles(C1RougeAvantVert c1, C2CommitSurRouge c2, C3FormatDuMessage c3,
                                   C4BranchePrincipale c4, C5GitAddGlobal c5, C6EcritureParScript c6) {

    /** Les réglages par défaut de chaque contrôle. */
    public static final ReglagesDesControles PAR_DEFAUT = new ReglagesDesControles(C1RougeAvantVert.PAR_DEFAUT,
            C2CommitSurRouge.PAR_DEFAUT, C3FormatDuMessage.PAR_DEFAUT, C4BranchePrincipale.PAR_DEFAUT,
            C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT);
}
