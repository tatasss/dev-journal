package dev.journal.persistance.markdown;

import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Releve;
import java.util.List;

/**
 * Relevé des recadrages au format markdown (format : docs/tech/recadrages.md) : le mode d'emploi
 * ({@link ModeDEmploi}), la synthèse ({@link Synthese}), puis une section par catégorie.
 */
public final class MarkdownReleve implements MiseEnFormeReleve {

    @Override
    public String mettreEnForme(Releve releve) {
        Textes textes = new Textes(releve);
        Libelles libelles = new Libelles(releve, textes);
        String entete = ModeDEmploi.entete(releve, textes);
        String suite = ModeDEmploi.regles(releve) + Synthese.de(releve, libelles)
                + sections(releve, libelles, new LignesDeTrace(releve, textes));
        // RG-0015 : la ligne de masquage, dans le mode d'emploi, compte les masques de tout le relevé.
        return entete + ModeDEmploi.masquage(masques(entete + suite)) + suite;
    }

    /** RG-0011 : une section par catégorie, dans l'ordre ; « aucun » sans motif. */
    private static String sections(Releve releve, Libelles libelles, LignesDeTrace lignes) {
        StringBuilder texte = new StringBuilder();
        for (Categorie categorie : Categorie.values()) {
            texte.append("\n## ").append(categorie.titre()).append("\n");
            List<MotifMesure> motifs = Synthese.motifs(releve, categorie);
            if (motifs.isEmpty()) {
                texte.append("\naucun\n");
            }
            motifs.forEach(mesure -> texte.append(motif(mesure, libelles, lignes)));
        }
        return texte.toString();
    }

    /** Un motif : sa récurrence, puis chacune de ses traces. */
    private static String motif(MotifMesure mesure, Libelles libelles, LignesDeTrace lignes) {
        StringBuilder texte = new StringBuilder("\n### ").append(libelles.titre(mesure)).append("\n\n");
        mesure.motif().traces().forEach(trace -> texte.append(lignes.lignes(trace)));
        return texte.toString();
    }

    /** RG-0015 : les « [secret masqué] » écrits dans le texte. */
    private static long masques(String texte) {
        long nombre = 0;
        for (int i = texte.indexOf(Masquage.MASQUE); i >= 0; i = texte.indexOf(Masquage.MASQUE, i + 1)) {
            nombre++;
        }
        return nombre;
    }
}
