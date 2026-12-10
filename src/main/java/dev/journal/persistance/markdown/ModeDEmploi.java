package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.aucunOuCompte;
import static dev.journal.persistance.markdown.Nombres.compte;
import static dev.journal.persistance.markdown.Nombres.nombre;

import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.ReglesDuReleve;
import dev.journal.domaine.recadrages.Releve;
import java.time.temporal.ChronoUnit;

/** RG-0011 : le titre et le mode d'emploi du relevé, lus avant tout le reste. */
final class ModeDEmploi {

    private ModeDEmploi() {
    }

    /** Le titre, puis la période, la lecture et l'avertissement sur les faux positifs. */
    static String entete(Releve releve, Textes textes) {
        Periode periode = releve.periode();
        long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
        return "# Relevé des recadrages — " + compte(semaines, "semaine") + " se terminant le "
                + periode.fin().toLocalDate() + "\n\n"
                + "## Mode d'emploi\n\n"
                + "Période : du " + Textes.moment(periode.debut().toLocalDateTime()) + " au "
                + Textes.moment(periode.fin().toLocalDateTime()) + ". "
                + compte(releve.sessionsAnalysees(), "session") + ", " + compte(releve.projetsAnalyses(), "projet")
                + ".\n"
                + "Plus ancien prompt humain trouvé : " + releve.plusAncienPrompt().map(textes::moment).orElse("aucun")
                + ".\n"
                + "Lecture : " + lecture(releve) + ".\n"
                + "Détection heuristique : faux positifs possibles, à écarter à la lecture.\n";
    }

    /** RG-0015 : le nombre de « [secret masqué] » écrits dans le relevé. */
    static String masquage(long masques) {
        return "Masquage : " + aucunOuCompte(masques, "aucun secret masqué", "secret masqué", "secrets masqués")
                + ".\n";
    }

    /** RG-0011 : une ligne de règle par signal, avec les marqueurs et les seuils en vigueur. */
    static String regles(Releve releve) {
        ReglesDuReleve regles = releve.regles();
        InstructionsRepetees.Seuils seuils = regles.seuils();
        return "Règles :\n"
                + "- Recadrage par le texte : prompt humain, hors premier de sa session, contenant un marqueur ("
                + String.join(", ", regles.marqueurs()) + ").\n"
                + "- Interruption : arrêt de Claude par l'utilisateur pendant une réponse ou un outil.\n"
                + "- Refus : action bloquée avant exécution, par un hook, le classifieur, une vérification "
                + "de sécurité ou l'utilisateur.\n"
                + "- Erreur d'outil : appel qu'un outil n'a pas pu exécuter.\n"
                + "- Commande en échec : commande shell terminée avec un code de sortie non nul.\n"
                + "- Instruction répétée : prompts proches (au moins " + nombre(seuils.motsMin())
                + " mots significatifs, " + nombre(seuils.partMin()) + " % de mots communs, "
                + nombre(seuils.motsMax()) + " mots au plus) dans au moins " + compte(seuils.sessionsMin(), "session")
                + ".\n"
                + "- Revert : commit dont le message contient « This reverts commit ».\n"
                + "- Extraits : " + compte(regles.limites().caracteres(), "caractère") + " par texte, "
                + compte(regles.limites().outils(), "outil") + " au plus.\n";
    }

    private static String lecture(Releve releve) {
        return aucunOuCompte(releve.lignesIgnorees(), "aucune ligne ignorée", "ligne ignorée", "lignes ignorées")
                + ", " + aucunOuCompte(releve.fichiersIllisibles(), "aucun fichier illisible", "fichier illisible",
                "fichiers illisibles");
    }
}
