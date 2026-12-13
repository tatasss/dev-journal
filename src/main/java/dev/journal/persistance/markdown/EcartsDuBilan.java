package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.compte;
import static dev.journal.persistance.markdown.Nombres.nombre;

import dev.journal.domaine.Projet;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.recadrages.Citation;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.NomsDesProjets;
import dev.journal.domaine.recadrages.Position;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** conformite-RG-0013 : les écarts listés d'un contrôle, avec leur contexte. */
final class EcartsDuBilan {

    private final ZoneId zone;
    private final Map<Projet, String> noms;
    private final LimitesExtrait limites;

    private EcartsDuBilan(ZoneId zone, Map<Projet, String> noms, LimitesExtrait limites) {
        this.zone = zone;
        this.noms = noms;
        this.limites = limites;
    }

    /** Les noms de projets sont ceux de tous les écarts du bilan, pour distinguer les homonymes. */
    static EcartsDuBilan de(Bilan bilan, LimitesExtrait limites) {
        Set<Projet> projets = bilan.occasions().stream().flatMap(occasion -> occasion.ecart().stream())
                .flatMap(ecart -> ecart.projet().stream()).collect(Collectors.toSet());
        return new EcartsDuBilan(bilan.periode().fin().getZone(), NomsDesProjets.de(projets), limites);
    }

    /** « Écarts : aucun. » ou la liste des écarts du contrôle. */
    String ecarts(Bilan bilan, Controle controle) {
        List<Occasion> ecarts = bilan.ecartsListes(controle);
        if (ecarts.isEmpty()) {
            return "Écarts : aucun.\n\n";
        }
        StringBuilder texte = new StringBuilder("Écarts (").append(nombre(bilan.ecarts(controle).size()))
                .append(") :\n\n");
        ecarts.forEach(occasion -> texte.append(ligne(occasion)));
        texte.append('\n');
        int omis = bilan.ecartsOmis(controle);
        if (omis > 0) {
            texte.append(compte(omis, "écart")).append(" omis.\n\n");
        }
        return texte.toString();
    }

    private String ligne(Occasion occasion) {
        StringBuilder texte = new StringBuilder("- ").append(Textes.moment(occasion.date().atZone(zone)
                .toLocalDateTime()));
        occasion.ecart().ifPresent(ecart -> contexte(texte, ecart));
        texte.append('\n');
        occasion.ecart().filter(ecart -> !ecart.enCause().isEmpty()).ifPresent(ecart -> texte
                .append("  > **Fichiers :** ").append(String.join(" ; ", ecart.enCause().stream()
                        .map(fichier -> fichier.sorte() + " `" + cite(fichier.chemin()) + "` (ligne "
                                + fichier.position().ligne() + ")").toList())).append('\n'));
        occasion.ecart().filter(ecart -> !ecart.lancements().isEmpty()).ifPresent(ecart -> texte
                .append("  > **Lancements :** ").append(String.join(" ; ", ecart.lancements().stream()
                        .map(this::lancement).toList())).append('\n'));
        return texte.toString();
    }

    /** Un lancement cité : sa commande, son issue, sa ligne dans le fichier de la session. */
    private String lancement(Ecart.LancementCite lancement) {
        String issue = switch (lancement.issue()) {
            case EN_ECHEC -> "en échec";
            case REUSSIE -> "réussi";
            case INCONNUE -> "d'issue inconnue";
        };
        return "`" + cite(lancement.commande()) + "` " + issue + " (ligne " + lancement.position().ligne() + ")";
    }

    private void contexte(StringBuilder texte, Ecart ecart) {
        texte.append(" · ").append(projet(ecart.projet()));
        ecart.session().ifPresent(session -> texte.append(" · ").append(cite(session.titre())).append(" (`")
                .append(session.id()).append("`)"));
        ecart.position().ifPresent(position -> texte.append(" · ").append(position(position)));
        // Un écart sans session (C3) donne son commit d'abord ; celui d'une session, après forme et commande.
        if (ecart.session().isEmpty()) {
            commit(texte, ecart);
        }
        if (!ecart.forme().isEmpty()) {
            texte.append(" · ").append(ecart.forme());
        }
        ecart.commande().ifPresent(commande -> texte.append(" · `").append(cite(commande)).append('`'));
        if (ecart.session().isPresent()) {
            commit(texte, ecart);
        }
        // Des fichiers en cause (C1) ont leur propre ligne ; les autres (C6) restent sur la ligne de l'écart.
        if (!ecart.fichiers().isEmpty() && ecart.enCause().isEmpty()) {
            texte.append(" · fichiers : ").append(String.join(", ", ecart.fichiers().stream()
                    .map(fichier -> "`" + cite(fichier) + "`").toList()));
        }
    }

    /** Le commit cité : identifiant court et première ligne, ou « sans identifiant ». */
    private void commit(StringBuilder texte, Ecart ecart) {
        ecart.commit().ifPresent(commit -> texte.append(" · commit ").append(commit.hashCourt()
                .map(hash -> "`" + hash + "` « " + cite(commit.premiereLigne()) + " »").orElse("sans identifiant")));
    }

    /**
     * Comme recadrages (RG-0010, RG-0015, TECH-07) : masqué, puis tronqué à la limite, la troncature signalée, et sur
     * une seule ligne, chaque saut remplacé par « ⏎ ».
     */
    private String cite(String texte) {
        Citation citation = Citation.de(texte, limites.caracteres());
        String extrait = citation.tronque()
                ? citation.extrait() + " … (tronqué, sur " + compte(citation.longueurOrigine(), "caractère") + ")"
                : citation.extrait();
        return extrait.replaceAll("\\R", "⏎");
    }

    private String projet(Optional<Projet> projet) {
        return projet.map(noms::get).orElse(Textes.INCONNU);
    }

    private static String position(Position position) {
        return "`" + position.fichier() + "`, ligne " + position.ligne();
    }
}
