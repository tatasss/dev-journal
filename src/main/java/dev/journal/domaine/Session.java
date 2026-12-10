package dev.journal.domaine;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Session principale Claude Code. Le répertoire de lancement peut manquer si le format change.
 * Les prompts humains et les appels au modèle sont dans l'ordre du fichier.
 */
public record Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts,
                      List<AppelModele> appels, Optional<BigDecimal> dernierCout,
                      Optional<String> titreDonne, Optional<String> titreGenere, int lignesIgnorees,
                      Set<String> issueDe) {

    /** RG-0007 : à défaut de titre, l'identifiant raccourci. */
    private static final int ID_COURT = 8;

    public Session {
        prompts = List.copyOf(prompts);
        appels = List.copyOf(appels);
        issueDe = Set.copyOf(issueDe);
    }

    /** Session issue d'aucune autre (RG-0013). */
    public Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts,
                   List<AppelModele> appels, Optional<BigDecimal> dernierCout,
                   Optional<String> titreDonne, Optional<String> titreGenere, int lignesIgnorees) {
        this(id, repertoireLancement, prompts, appels, dernierCout, titreDonne, titreGenere, lignesIgnorees, Set.of());
    }

    /** Session lue sans ligne ignorée (RG-0009). */
    public Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts,
                   List<AppelModele> appels, Optional<BigDecimal> dernierCout,
                   Optional<String> titreDonne, Optional<String> titreGenere) {
        this(id, repertoireLancement, prompts, appels, dernierCout, titreDonne, titreGenere, 0);
    }

    /** Session sans titre. */
    public Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts,
                   List<AppelModele> appels, Optional<BigDecimal> dernierCout) {
        this(id, repertoireLancement, prompts, appels, dernierCout, Optional.empty(), Optional.empty());
    }

    /** Session sans coût enregistré. */
    public Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts,
                   List<AppelModele> appels) {
        this(id, repertoireLancement, prompts, appels, Optional.empty());
    }

    /** Session dont les appels au modèle ne sont pas connus ou pas utiles. */
    public Session(String id, Optional<Path> repertoireLancement, List<PromptHumain> prompts) {
        this(id, repertoireLancement, prompts, List.of());
    }

    /** Session dont les prompts ne sont pas connus ou pas utiles. */
    public Session(String id, Optional<Path> repertoireLancement) {
        this(id, repertoireLancement, List.of());
    }

    /** La même session avec d'autres prompts et appels, tous ses autres champs gardés (RG-0013). */
    public Session avecEntrees(List<PromptHumain> autresPrompts, List<AppelModele> autresAppels) {
        return new Session(id, repertoireLancement, autresPrompts, autresAppels, dernierCout, titreDonne, titreGenere,
                lignesIgnorees, issueDe);
    }

    /** RG-0003 : la session fait partie de la semaine si un de ses prompts humains y est horodaté. */
    public boolean faitPartieDe(Semaine semaine) {
        return !promptsDans(semaine).isEmpty();
    }

    /** RG-0003 (Q11) : à cheval si un prompt humain est hors de la semaine. */
    public boolean estACheval(Semaine semaine) {
        return promptsDans(semaine).size() < prompts.size();
    }

    /** RG-0003 : les chiffres d'une session sont limités à ce qui s'est passé pendant la semaine. */
    public List<PromptHumain> promptsDans(Semaine semaine) {
        return prompts.stream().filter(prompt -> semaine.contient(prompt.horodatage())).toList();
    }

    /** RG-0005 : seuls les appels au modèle horodatés dans la semaine comptent. */
    public Tokens tokensDans(Semaine semaine) {
        return appels.stream()
                .filter(appel -> semaine.contient(appel.horodatage()))
                .map(AppelModele::tokens)
                .reduce(Tokens.AUCUN, Tokens::plus);
    }

    /** RG-0006 : coût de la session pour la semaine. */
    public Cout coutDans(Semaine semaine) {
        if (estACheval(semaine)) {
            return new Cout.NonRepartissable();
        }
        return dernierCout.<Cout>map(Cout.Connu::new).orElse(new Cout.NonDisponible());
    }

    /** RG-0007 : titre sous lequel la session est affichée. */
    public String titreAffiche() {
        return titreDonne.or(() -> titreGenere).map(titre -> titre.replaceAll("\\R", " ")).orElse(idCourt(id));
    }

    /** RG-0007 : les 8 premiers caractères de l'identifiant (ou l'identifiant entier s'il est plus court). */
    public static String idCourt(String id) {
        return id.substring(0, Math.min(ID_COURT, id.length()));
    }
}
