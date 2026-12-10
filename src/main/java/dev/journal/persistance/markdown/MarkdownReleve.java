package dev.journal.persistance.markdown;

import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.domaine.Commit;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Recurrence;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.Resultat;
import dev.journal.domaine.recadrages.RevertDuProjet;
import dev.journal.domaine.recadrages.SessionCitee;
import dev.journal.domaine.recadrages.Signal;
import dev.journal.domaine.recadrages.Trace;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Relevé des recadrages au format markdown (format : docs/tech/recadrages.md). */
public final class MarkdownReleve implements MiseEnFormeReleve {

    private static final String INCONNU = "inconnu";
    private static final String INCONNUE = "inconnue";
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    @Override
    public String mettreEnForme(Releve releve) {
        Periode periode = releve.periode();
        long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
        StringBuilder texte = new StringBuilder()
                .append("# Relevé des recadrages — ").append(compte(semaines, "semaine"))
                .append(" se terminant le ").append(periode.fin().toLocalDate()).append("\n\n")
                .append("## Mode d'emploi\n\n")
                .append("Période : du ").append(MOMENT.format(periode.debut()))
                .append(" au ").append(MOMENT.format(periode.fin())).append(". ")
                .append(compte(releve.sessionsAnalysees(), "session")).append(", ")
                .append(compte(releve.projetsAnalyses(), "projet")).append(".\n")
                .append("Plus ancien prompt humain trouvé : ")
                .append(releve.plusAncienPrompt()
                        .map(instant -> MOMENT.format(instant.atZone(periode.fin().getZone())))
                        .orElse("aucun")).append(".\n")
                .append("Lecture : ")
                .append(aucunOuCompte(releve.lignesIgnorees(), "aucune ligne ignorée", "ligne ignorée", "lignes ignorées"))
                .append(", ")
                .append(aucunOuCompte(releve.fichiersIllisibles(), "aucun fichier illisible", "fichier illisible",
                        "fichiers illisibles"))
                .append(".\n")
                .append("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n");
        synthese(texte, releve);
        premiersMotifs(texte, releve);
        for (Categorie categorie : Categorie.values()) {
            categorie(texte, releve, categorie);
        }
        return texte.toString();
    }

    /** Une catégorie : chacun de ses motifs, avec sa récurrence puis ses occurrences ; « aucun » sans motif. */
    private static void categorie(StringBuilder texte, Releve releve, Categorie categorie) {
        texte.append("\n## ").append(categorie.titre()).append("\n");
        List<MotifMesure> motifs = releve.motifs().stream()
                .filter(mesure -> mesure.motif().categorie() == categorie).toList();
        if (motifs.isEmpty()) {
            texte.append("\naucun\n");
        }
        Map<Occurrence, Extrait> extraits = new HashMap<>();
        releve.extraits().forEach(extrait -> extraits.put(extrait.occurrence(), extrait));
        for (MotifMesure mesure : motifs) {
            Recurrence recurrence = mesure.recurrence();
            texte.append("\n### ").append(libelle(mesure)).append(" — ")
                    .append(compte(recurrence.occurrences(), "occurrence")).append(", ")
                    .append(compte(recurrence.sessions(), "session")).append(", ")
                    .append(compte(recurrence.semaines(), "semaine")).append(", ")
                    .append(recurrence.portee(releve.nomsDesProjets())).append("\n\n");
            for (Trace trace : mesure.motif().traces()) {
                if (trace instanceof Occurrence occurrence && extraits.containsKey(occurrence)) {
                    Extrait extrait = extraits.get(occurrence);
                    texte.append("- ").append(situation(extrait, releve)).append(" · ")
                            .append(detail(occurrence)).append("\n");
                    extrait.contexte().ifPresent(contexte -> contexte(texte, occurrence, contexte));
                }
                if (trace instanceof RevertDuProjet revert) {
                    texte.append("- ").append(revert(revert, releve)).append("\n");
                }
                if (trace instanceof InstructionsRepetees.Candidat candidat) {
                    texte.append("- ").append(situation(candidat, releve)).append(" · « ")
                            .append(masque(candidat.prompt().texte())).append(" »\n");
                }
            }
        }
    }

    /** RG-0010 : date et heure locales, projet, session (titre et identifiant), fichier et ligne. */
    private static String situation(Extrait extrait, Releve releve) {
        Position position = extrait.occurrence().position();
        return MOMENT.format(extrait.moment()) + " · "
                + extrait.projet().map(releve.nomsDesProjets()::get).orElse(INCONNU) + " · "
                + masque(extrait.titreSession()) + " (`" + extrait.idSession() + "`) · `" + position.fichier()
                + "`, ligne " + position.ligne();
    }

    /**
     * RG-0008 : le revert, son projet, son commit et chaque commit annulé. Les identifiants courts sont ceux du
     * relevé, jamais masqués ; le sujet d'un commit l'est.
     */
    private static String revert(RevertDuProjet revert, Releve releve) {
        Commit commit = revert.revert().commit().commit();
        String annules = String.join(" ; ", revert.revert().annules().stream().map(annule -> "annule `"
                + annule.commit().map(connu -> connu.commit().hashCourt())
                .orElse(annule.hashCite().substring(0, Math.min(7, annule.hashCite().length()))) + "` "
                + annule.commit().map(connu -> "« " + masque(connu.commit().sujet()) + " »"
                + (annule.coEcritParClaude() ? ", co-écrit par Claude" : "")).orElse("(commit « inconnu »)"))
                .toList());
        return MOMENT.format(commit.dateAuteur().atZone(releve.periode().fin().getZone())) + " · "
                + Optional.ofNullable(releve.nomsDesProjets().get(revert.projet())).orElse(INCONNU) + " · `"
                + commit.hashCourt() + "` · " + annules;
    }

    /** RG-0006 : un prompt d'une instruction répétée, situé dans sa session. */
    private static String situation(InstructionsRepetees.Candidat candidat, Releve releve) {
        Optional<SessionCitee> session = Optional.ofNullable(releve.sessions().get(candidat.session()));
        Position position = candidat.prompt().position();
        return MOMENT.format(candidat.moment().atZone(releve.periode().fin().getZone())) + " · "
                + session.flatMap(SessionCitee::projet).map(releve.nomsDesProjets()::get).orElse(INCONNU) + " · "
                + session.map(SessionCitee::titre).map(MarkdownReleve::masque).orElse(INCONNU)
                + " (`" + candidat.session() + "`) · `" + position.fichier() + "`, ligne " + position.ligne();
    }

    /** Ce que dit le signal de l'occurrence. */
    private static String detail(Occurrence occurrence) {
        return switch (occurrence.signal()) {
            case Signal.Refus refus -> outil(refus.outil()) + " · " + raison(refus.refus()) + " · "
                    + guillemets(refus.refus().message());
            case Signal.ErreurOutil erreur -> outil(erreur.outil()) + " · « " + masque(erreur.message()) + " »";
            case Signal.CommandeEnEchec echec -> "`" + echec.commande().map(MarkdownReleve::masque).orElse(INCONNUE)
                    + "` · code de sortie " + echec.code() + " · " + echec.premiereLigne()
                    .map(ligne -> "« " + masque(ligne) + " »").orElse("première ligne « inconnue »");
            case Signal.Recadrage recadrage -> "marqueurs : " + String.join(", ", recadrage.marqueurs());
            case Signal.Interruption interruption -> pendant(interruption);
            default -> "";
        };
    }

    /** {@code Bash `git status`} ; l'outil et sa cible « inconnue » s'ils manquent (RG-0012). */
    private static String outil(Optional<Signal.Outil> outil) {
        return outil.map(connu -> connu.nom() + " `" + connu.cible().map(MarkdownReleve::masque).orElse(INCONNUE)
                + "`").orElse("outil inconnu");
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
    private static String guillemets(Optional<String> texte) {
        return texte.map(connu -> "« " + masque(connu) + " »").orElse("raison « inconnue »");
    }

    private static String masque(String texte) {
        return Masquage.masquer(texte).texte();
    }

    /** RG-0011 : par catégorie, motifs, occurrences, sessions et projets distincts (une session comptée une fois). */
    private static void synthese(StringBuilder texte, Releve releve) {
        texte.append("\n## Synthèse\n\n")
                .append("| Catégorie | Motifs | Occurrences | Sessions | Projets |\n")
                .append("| --- | ---: | ---: | ---: | ---: |\n");
        for (Categorie categorie : Categorie.values()) {
            List<MotifMesure> motifs = releve.motifs().stream()
                    .filter(mesure -> mesure.motif().categorie() == categorie).toList();
            long occurrences = motifs.stream().mapToLong(mesure -> mesure.recurrence().occurrences()).sum();
            long sessions = motifs.stream().flatMap(mesure -> mesure.motif().traces().stream())
                    .flatMap(trace -> trace.idSession().stream()).distinct().count();
            long projets = motifs.stream().flatMap(mesure -> mesure.recurrence().projets().stream()).distinct().count();
            texte.append("| ").append(categorie.titre()).append(" | ").append(nombre(motifs.size()))
                    .append(" | ").append(nombre(occurrences)).append(" | ").append(nombre(sessions))
                    .append(" | ").append(nombre(projets)).append(" |\n");
        }
    }

    /** RG-0011 : les 10 premiers motifs, toutes catégories confondues, dans l'ordre de RG-0009. */
    private static void premiersMotifs(StringBuilder texte, Releve releve) {
        texte.append("\n### Les 10 motifs qui touchent le plus de sessions\n\n");
        if (releve.motifs().isEmpty()) {
            texte.append("aucun\n");
        }
        List<MotifMesure> premiers = releve.motifs().subList(0, Math.min(10, releve.motifs().size()));
        for (int i = 0; i < premiers.size(); i++) {
            MotifMesure mesure = premiers.get(i);
            texte.append(i + 1).append(". ").append(mesure.motif().categorie().singulier()).append(" · ")
                    .append(libelle(mesure)).append(" — ").append(recurrence(mesure, releve)).append("\n");
        }
    }

    /** Le libellé d'un motif, masqué (RG-0015). */
    private static String libelle(MotifMesure mesure) {
        if (mesure.motif().traces().getFirst() instanceof Occurrence occurrence
                && occurrence.signal() instanceof Signal.Recadrage recadrage) {
            return "« " + masque(recadrage.prompt()) + " »";
        }
        if (mesure.motif().traces().getFirst() instanceof Occurrence occurrence
                && occurrence.signal() instanceof Signal.Interruption interruption) {
            return pendant(interruption);
        }
        if (mesure.motif().traces().getFirst() instanceof RevertDuProjet revert) {
            return "« " + masque(revert.revert().commit().commit().sujet()) + " »";
        }
        if (mesure.motif().traces().getFirst() instanceof InstructionsRepetees.Candidat candidat) {
            return "« " + masque(candidat.prompt().texte()) + " »";
        }
        return masque(mesure.motif().cle());
    }

    /** RG-0003 : l'outil en cours quand l'utilisateur a interrompu, ou « réponse en cours ». */
    private static String pendant(Signal.Interruption interruption) {
        return "pendant " + interruption.outil().map(outil -> outil(Optional.of(outil))).orElse("« réponse en cours »");
    }

    /** RG-0010 : le prompt, la dernière réponse et les outils appelés depuis le prompt précédent. */
    private static void contexte(StringBuilder texte, Occurrence occurrence, Contexte contexte) {
        if (occurrence.signal() instanceof Signal.Recadrage recadrage) {
            citation(texte, "Prompt", recadrage.prompt());
        }
        if (occurrence.signal() instanceof Signal.Interruption interruption) {
            interruption.prompt().ifPresentOrElse(prompt -> citation(texte, "Prompt rattaché", prompt),
                    () -> texte.append("  > **Prompt rattaché :** aucun\n"));
        }
        contexte.reponse().ifPresentOrElse(reponse -> citation(texte, "Dernière réponse", reponse),
                () -> texte.append("  > **Dernière réponse :** aucune\n"));
        texte.append("  > **Outils depuis le prompt précédent (").append(nombre(contexte.nombreOutils()))
                .append(") :** ");
        texte.append(contexte.outils().isEmpty() ? "aucun"
                : String.join(" ; ", contexte.outils().stream().map(outil -> outil(Optional.of(outil))).toList()));
        texte.append("\n");
    }

    /** Une ligne de citation, masquée ; un texte de plusieurs lignes reste dans la citation. */
    private static void citation(StringBuilder texte, String titre, String contenu) {
        texte.append("  > **").append(titre).append(" :** ")
                .append(masque(contenu).replaceAll("\\R", "\n  > ")).append("\n");
    }

    /** {@code 3 sessions, 3 occurrences, plusieurs projets (dev-journal, emploie)}. */
    private static String recurrence(MotifMesure mesure, Releve releve) {
        return compte(mesure.recurrence().sessions(), "session") + ", "
                + compte(mesure.recurrence().occurrences(), "occurrence") + ", "
                + mesure.recurrence().portee(releve.nomsDesProjets());
    }

    /** {@code 1 session}, {@code 1 200 sessions} : chiffres groupés par trois, nom accordé. */
    private static String compte(long nombre, String nom) {
        return nombre(nombre) + " " + nom + (nombre > 1 ? "s" : "");
    }

    /** {@code aucune ligne ignorée}, {@code 1 ligne ignorée}, {@code 1 200 lignes ignorées}. */
    private static String aucunOuCompte(long nombre, String aucun, String singulier, String pluriel) {
        if (nombre == 0) {
            return aucun;
        }
        return nombre(nombre) + " " + (nombre == 1 ? singulier : pluriel);
    }

    /** Chiffres groupés par trois, séparés par une espace ordinaire, comme rapportHebdo. */
    private static String nombre(long nombre) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", symboles).format(nombre);
    }
}
