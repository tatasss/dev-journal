package dev.journal.persistance.markdown;

import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.domaine.Commit;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Citation;
import dev.journal.domaine.recadrages.Contexte;
import dev.journal.domaine.recadrages.Extrait;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Recurrence;
import dev.journal.domaine.recadrages.ReglesDuReleve;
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
        return new Redaction(releve).rediger();
    }

    /** L'écriture d'un relevé : son contenu et le texte produit. */
    private static final class Redaction {

        private final Releve releve;
        private final StringBuilder texte = new StringBuilder();

        Redaction(Releve releve) {
            this.releve = releve;
        }

        String rediger() {
            Periode periode = releve.periode();
            long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
            texte.append("# Relevé des recadrages — ").append(compte(semaines, "semaine"))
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
                    .append(aucunOuCompte(releve.lignesIgnorees(), "aucune ligne ignorée", "ligne ignorée",
                            "lignes ignorées"))
                    .append(", ")
                    .append(aucunOuCompte(releve.fichiersIllisibles(), "aucun fichier illisible", "fichier illisible",
                            "fichiers illisibles"))
                    .append(".\n")
                    .append("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n");
            int masquages = texte.length();
            regles();
            synthese();
            premiersMotifs();
            for (Categorie categorie : Categorie.values()) {
                categorie(categorie);
            }
            texte.insert(masquages, "Masquage : " + aucunOuCompte(compterMasquages(), "aucun secret masqué",
                    "secret masqué", "secrets masqués") + ".\n");
            return texte.toString();
        }

        /** RG-0011 : une ligne de règle par signal, avec les marqueurs et les seuils en vigueur. */
        private void regles() {
            ReglesDuReleve regles = releve.regles();
            InstructionsRepetees.Seuils seuils = regles.seuils();
            texte.append("Règles :\n")
                    .append("- Recadrage par le texte : prompt humain, hors premier de sa session, contenant un ")
                    .append("marqueur (").append(String.join(", ", regles.marqueurs())).append(").\n")
                    .append("- Interruption : arrêt de Claude par l'utilisateur pendant une réponse ou un outil.\n")
                    .append("- Refus : action bloquée avant exécution, par un hook, le classifieur, une vérification ")
                    .append("de sécurité ou l'utilisateur.\n")
                    .append("- Erreur d'outil : appel qu'un outil n'a pas pu exécuter.\n")
                    .append("- Commande en échec : commande shell terminée avec un code de sortie non nul.\n")
                    .append("- Instruction répétée : prompts proches (au moins ").append(nombre(seuils.motsMin()))
                    .append(" mots significatifs, ").append(nombre(seuils.partMin())).append(" % de mots communs, ")
                    .append(nombre(seuils.motsMax())).append(" mots au plus) dans au moins ")
                    .append(compte(seuils.sessionsMin(), "session")).append(".\n")
                    .append("- Revert : commit dont le message contient « This reverts commit ».\n")
                    .append("- Extraits : ").append(compte(regles.limites().caracteres(), "caractère"))
                    .append(" par texte, ").append(compte(regles.limites().outils(), "outil")).append(" au plus.\n");
        }

        /** RG-0015 : les « [secret masqué] » écrits dans le fichier. */
        private long compterMasquages() {
            long nombre = 0;
            for (int i = texte.indexOf(Masquage.MASQUE); i >= 0; i = texte.indexOf(Masquage.MASQUE, i + 1)) {
                nombre++;
            }
            return nombre;
        }

        /** Une catégorie : chacun de ses motifs, avec sa récurrence puis ses occurrences ; « aucun » sans motif. */
        private void categorie(Categorie categorie) {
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
                        texte.append("- ").append(situation(extrait)).append(" · ")
                                .append(detail(occurrence)).append("\n");
                        extrait.contexte().ifPresent(contexte -> contexte(occurrence, contexte));
                    }
                    if (trace instanceof RevertDuProjet revert) {
                        texte.append("- ").append(revert(revert)).append("\n");
                    }
                    if (trace instanceof InstructionsRepetees.Candidat candidat) {
                        texte.append("- ").append(situation(candidat)).append(" · « ")
                                .append(masque(candidat.prompt().texte())).append(" »\n");
                    }
                }
            }
        }

        /** RG-0010 : date et heure locales, projet, session (titre et identifiant), fichier et ligne. */
        private String situation(Extrait extrait) {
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
        private String revert(RevertDuProjet revert) {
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
        private String situation(InstructionsRepetees.Candidat candidat) {
            Optional<SessionCitee> session = Optional.ofNullable(releve.sessions().get(candidat.session()));
            Position position = candidat.prompt().position();
            return MOMENT.format(candidat.moment().atZone(releve.periode().fin().getZone())) + " · "
                    + session.flatMap(SessionCitee::projet).map(releve.nomsDesProjets()::get).orElse(INCONNU) + " · "
                    + session.map(SessionCitee::titre).map(this::masque).orElse(INCONNU)
                    + " (`" + candidat.session() + "`) · `" + position.fichier() + "`, ligne " + position.ligne();
        }

        /** Ce que dit le signal de l'occurrence. */
        private String detail(Occurrence occurrence) {
            return switch (occurrence.signal()) {
                case Signal.Refus refus -> outil(refus.outil()) + " · " + raison(refus.refus()) + " · "
                        + guillemets(refus.refus().message());
                case Signal.ErreurOutil erreur -> outil(erreur.outil()) + " · « " + masque(erreur.message()) + " »";
                case Signal.CommandeEnEchec echec -> "`" + echec.commande().map(this::masque).orElse(INCONNUE)
                        + "` · code de sortie " + echec.code() + " · " + echec.premiereLigne()
                        .map(ligne -> "« " + masque(ligne) + " »").orElse("première ligne « inconnue »");
                case Signal.Recadrage recadrage -> "marqueurs : " + String.join(", ", recadrage.marqueurs());
                case Signal.Interruption interruption -> pendant(interruption);
            };
        }

        /** {@code Bash `git status`} ; l'outil et sa cible « inconnue » s'ils manquent (RG-0012). */
        private String outil(Optional<Signal.Outil> outil) {
            return outil.map(connu -> connu.nom() + " `" + connu.cible().map(this::masque).orElse(INCONNUE)
                    + "`").orElse("outil inconnu");
        }

        /** L'origine du refus et sa raison : hook, catégorie du classifieur. */
        private String raison(Resultat.Refus refus) {
            return switch (refus.origine()) {
                case HOOK -> "hook " + refus.hook().orElse(INCONNU);
                case CLASSIFIEUR -> "classifieur, catégorie " + refus.categorie().orElse(INCONNUE);
                case VERIFICATION_SECURITE, UTILISATEUR -> refus.origine().libelle();
            };
        }

        /** Un texte cité, masqué, entre guillemets ; « inconnue » s'il manque (RG-0012). */
        private String guillemets(Optional<String> texte) {
            return texte.map(connu -> "« " + masque(connu) + " »").orElse("raison « inconnue »");
        }

        /**
         * Un texte copié hors citation (titre de motif, ligne d'occurrence) : masqué, tronqué, et sur une seule ligne,
         * chaque saut de ligne remplacé par « ⏎ » (recadrages-TECH-07).
         */
        private String masque(String texte) {
            return cite(texte).replaceAll("\\R", "⏎");
        }

        /** RG-0015, RG-0010 : un texte copié, masqué puis tronqué à la limite ; la troncature est signalée. */
        private String cite(String texte) {
            Citation citation = Citation.de(texte, releve.regles().limites().caracteres());
            return citation.tronque()
                    ? citation.extrait() + " … (tronqué, sur " + compte(citation.longueurOrigine(), "caractère") + ")"
                    : citation.extrait();
        }

        /** RG-0011 : par catégorie, motifs, occurrences, sessions et projets distincts (une session une fois). */
        private void synthese() {
            texte.append("\n## Synthèse\n\n")
                    .append("| Catégorie | Motifs | Occurrences | Sessions | Projets |\n")
                    .append("| --- | ---: | ---: | ---: | ---: |\n");
            for (Categorie categorie : Categorie.values()) {
                List<MotifMesure> motifs = releve.motifs().stream()
                        .filter(mesure -> mesure.motif().categorie() == categorie).toList();
                long occurrences = motifs.stream().mapToLong(mesure -> mesure.recurrence().occurrences()).sum();
                long sessions = motifs.stream().flatMap(mesure -> mesure.motif().traces().stream())
                        .flatMap(trace -> trace.idSession().stream()).distinct().count();
                long projets = motifs.stream().flatMap(mesure -> mesure.recurrence().projets().stream())
                        .distinct().count();
                texte.append("| ").append(categorie.titre()).append(" | ").append(nombre(motifs.size()))
                        .append(" | ").append(nombre(occurrences)).append(" | ").append(nombre(sessions))
                        .append(" | ").append(nombre(projets)).append(" |\n");
            }
        }

        /** RG-0011 : les 10 premiers motifs, toutes catégories confondues, dans l'ordre de RG-0009. */
        private void premiersMotifs() {
            texte.append("\n### Les 10 motifs qui touchent le plus de sessions\n\n");
            if (releve.motifs().isEmpty()) {
                texte.append("aucun\n");
            }
            List<MotifMesure> premiers = releve.motifs().subList(0, Math.min(10, releve.motifs().size()));
            for (int i = 0; i < premiers.size(); i++) {
                MotifMesure mesure = premiers.get(i);
                texte.append(i + 1).append(". ").append(mesure.motif().categorie().singulier()).append(" · ")
                        .append(libelle(mesure)).append(" — ").append(recurrence(mesure)).append("\n");
            }
        }

        /** Le libellé d'un motif, masqué (RG-0015). */
        private String libelle(MotifMesure mesure) {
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
        private String pendant(Signal.Interruption interruption) {
            return "pendant " + interruption.outil().map(outil -> outil(Optional.of(outil)))
                    .orElse("« réponse en cours »");
        }

        /** RG-0010 : le prompt, la dernière réponse et les outils appelés depuis le prompt précédent. */
        private void contexte(Occurrence occurrence, Contexte contexte) {
            if (occurrence.signal() instanceof Signal.Recadrage recadrage) {
                citation("Prompt", recadrage.prompt());
            }
            if (occurrence.signal() instanceof Signal.Interruption interruption) {
                interruption.prompt().ifPresentOrElse(prompt -> citation("Prompt rattaché", prompt),
                        () -> texte.append("  > **Prompt rattaché :** aucun\n"));
            }
            contexte.reponse().ifPresentOrElse(reponse -> citation("Dernière réponse", reponse),
                    () -> texte.append("  > **Dernière réponse :** aucune\n"));
            texte.append("  > **Outils depuis le prompt précédent (").append(nombre(contexte.nombreOutils()))
                    .append(") :** ");
            texte.append(contexte.outils().isEmpty() ? "aucun"
                    : String.join(" ; ", contexte.outils().stream().map(outil -> outil(Optional.of(outil))).toList()));
            texte.append("\n");
        }

        /** Une ligne de citation, masquée ; un texte de plusieurs lignes reste dans la citation. */
        private void citation(String titre, String contenu) {
            texte.append("  > **").append(titre).append(" :** ")
                    .append(cite(contenu).replaceAll("\\R", "\n  > ")).append("\n");
        }

        /** {@code 3 sessions, 3 occurrences, plusieurs projets (dev-journal, emploie)}. */
        private String recurrence(MotifMesure mesure) {
            return compte(mesure.recurrence().sessions(), "session") + ", "
                    + compte(mesure.recurrence().occurrences(), "occurrence") + ", "
                    + mesure.recurrence().portee(releve.nomsDesProjets());
        }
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
