package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.nombre;
import static dev.journal.persistance.markdown.Textes.INCONNU;
import static dev.journal.persistance.markdown.Textes.INCONNUE;

import dev.journal.domaine.Commit;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Resultat;
import dev.journal.domaine.recadrages.Revert;
import dev.journal.domaine.recadrages.RevertDuProjet;
import dev.journal.domaine.recadrages.SessionCitee;
import dev.journal.domaine.recadrages.Signal;
import dev.journal.domaine.recadrages.Trace;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** RG-0010 : les lignes d'une trace dans la section de son motif, avec le contexte de l'occurrence. */
final class LignesDeTrace {

    private static final String CITATION = "  > **";

    private final Releve releve;
    private final Textes textes;
    private final Map<Occurrence, Extrait> extraits = new HashMap<>();

    LignesDeTrace(Releve releve, Textes textes) {
        this.releve = releve;
        this.textes = textes;
        releve.extraits().forEach(extrait -> extraits.put(extrait.occurrence(), extrait));
    }

    /** Les lignes de la trace ; rien pour une occurrence sans extrait. */
    String lignes(Trace trace) {
        return switch (trace) {
            case Occurrence occurrence -> Optional.ofNullable(extraits.get(occurrence))
                    .map(extrait -> occurrence(occurrence, extrait)).orElse("");
            case RevertDuProjet revert -> "- " + revert(revert) + "\n";
            case InstructionsRepetees.Candidat candidat -> "- " + situation(candidat) + " · « "
                    + textes.masque(candidat.prompt().texte()) + " »\n";
        };
    }

    private String occurrence(Occurrence occurrence, Extrait extrait) {
        return "- " + situation(extrait) + " · " + detail(occurrence.signal()) + "\n"
                + extrait.contexte().map(contexte -> contexte(occurrence.signal(), contexte)).orElse("");
    }

    /** Date et heure locales, projet, session (titre et identifiant), fichier et ligne. */
    private String situation(Extrait extrait) {
        return Textes.moment(extrait.moment()) + " · " + textes.projet(extrait.projet()) + " · "
                + textes.masque(extrait.titreSession()) + " (`" + extrait.idSession() + "`) · "
                + position(extrait.occurrence().position());
    }

    /** RG-0006 : un prompt d'une instruction répétée, situé dans sa session. */
    private String situation(InstructionsRepetees.Candidat candidat) {
        Optional<SessionCitee> session = Optional.ofNullable(releve.sessions().get(candidat.session()));
        return textes.moment(candidat.moment()) + " · " + textes.projet(session.flatMap(SessionCitee::projet))
                + " · " + session.map(SessionCitee::titre).map(textes::masque).orElse(INCONNU)
                + " (`" + candidat.session() + "`) · " + position(candidat.prompt().position());
    }

    private static String position(Position position) {
        return "`" + position.fichier() + "`, ligne " + position.ligne();
    }

    /**
     * RG-0008 : le revert, son projet, son commit et chaque commit annulé. Les identifiants courts sont ceux du
     * relevé, jamais masqués ; le sujet d'un commit l'est.
     */
    private String revert(RevertDuProjet revert) {
        Commit commit = revert.revert().commit().commit();
        return textes.moment(commit.dateAuteur()) + " · " + textes.projet(Optional.of(revert.projet())) + " · `"
                + commit.hashCourt() + "` · "
                + String.join(" ; ", revert.revert().annules().stream().map(this::annule).toList());
    }

    private String annule(Revert.Annule annule) {
        String hash = annule.commit().map(connu -> connu.commit().hashCourt())
                .orElse(annule.hashCite().substring(0, Math.min(7, annule.hashCite().length())));
        String sujet = annule.commit().map(connu -> "« " + textes.masque(connu.commit().sujet()) + " »"
                + (annule.coEcritParClaude() ? ", co-écrit par Claude" : "")).orElse("(commit « inconnu »)");
        return "annule `" + hash + "` " + sujet;
    }

    /** Ce que dit le signal de l'occurrence. */
    private String detail(Signal signal) {
        return switch (signal) {
            case Signal.Refus refus -> textes.outil(refus.outil()) + " · " + raison(refus.refus()) + " · "
                    + guillemets(refus.refus().message());
            case Signal.ErreurOutil erreur -> textes.outil(erreur.outil()) + " · « " + textes.masque(erreur.message())
                    + " »";
            case Signal.CommandeEnEchec echec -> "`" + echec.commande().map(textes::masque).orElse(INCONNUE)
                    + "` · code de sortie " + echec.code() + " · " + echec.premiereLigne()
                    .map(ligne -> "« " + textes.masque(ligne) + " »").orElse("première ligne « inconnue »");
            case Signal.Recadrage recadrage -> "marqueurs : " + String.join(", ", recadrage.marqueurs());
            case Signal.Interruption interruption -> textes.pendant(interruption);
        };
    }

    /** L'origine du refus et sa raison : hook, catégorie du classifieur. */
    private static String raison(Resultat.Refus refus) {
        return switch (refus.origine()) {
            case HOOK -> "hook " + refus.hook().orElse(INCONNU);
            case CLASSIFIEUR -> "classifieur, catégorie " + refus.categorie().orElse(INCONNUE);
            case VERIFICATION_SECURITE, UTILISATEUR -> refus.origine().libelle();
        };
    }

    /** Un texte cité, masqué, entre guillemets ; « inconnue » s'il manque (RG-0012). */
    private String guillemets(Optional<String> texte) {
        return texte.map(connu -> "« " + textes.masque(connu) + " »").orElse("raison « inconnue »");
    }

    /** RG-0010 : le prompt, la dernière réponse et les outils appelés depuis le prompt précédent. */
    private String contexte(Signal signal, Contexte contexte) {
        return prompt(signal)
                + contexte.reponse().map(reponse -> citation("Dernière réponse", reponse))
                .orElse(CITATION + "Dernière réponse :** aucune\n")
                + CITATION + "Outils depuis le prompt précédent (" + nombre(contexte.nombreOutils()) + ") :** "
                + (contexte.outils().isEmpty() ? "aucun" : String.join(" ; ",
                contexte.outils().stream().map(outil -> textes.outil(Optional.of(outil))).toList()))
                + "\n";
    }

    private String prompt(Signal signal) {
        return switch (signal) {
            case Signal.Recadrage recadrage -> citation("Prompt", recadrage.prompt());
            case Signal.Interruption interruption -> interruption.prompt()
                    .map(prompt -> citation("Prompt rattaché", prompt))
                    .orElse(CITATION + "Prompt rattaché :** aucun\n");
            case Signal.Refus _, Signal.ErreurOutil _, Signal.CommandeEnEchec _ -> "";
        };
    }

    /** Une ligne de citation, masquée ; un texte de plusieurs lignes reste dans la citation. */
    private String citation(String titre, String contenu) {
        return CITATION + titre + " :** " + textes.cite(contenu).replaceAll("\\R", "\n  > ") + "\n";
    }
}
