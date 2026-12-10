package dev.journal.domaine.recadrages;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** RG-0006 : prompts humains proches venant de plusieurs sessions. */
public final class InstructionsRepetees {

    /** Mots vides par défaut, en forme normalisée (docs/tech/recadrages.md, « Instructions répétées »). */
    public static final Set<String> MOTS_VIDES_PAR_DEFAUT = Set.of(
            "a", "ai", "au", "aux", "avec", "avant", "apres", "as", "c", "ca", "ce", "ces", "cet", "cette", "d",
            "dans", "de", "des", "du", "elle", "elles", "en", "est", "et", "eu", "il", "ils", "j", "je", "l", "la",
            "le", "les", "leur", "leurs", "lui", "m", "ma", "mais", "me", "mes", "moi", "mon", "n", "ne", "ni",
            "nos", "notre", "nous", "on", "ou", "par", "pas", "pour", "qu", "que", "qui", "s", "sa", "sans", "se",
            "ses", "si", "son", "sur", "t", "ta", "te", "tes", "toi", "ton", "tu", "un", "une", "vos", "votre",
            "vous", "y", "ete", "etre", "sont", "suis", "es", "sommes", "etes", "ont", "avons", "avez", "plus",
            "tout", "tous", "toute", "toutes", "bien", "aussi", "alors", "donc", "comme", "deja", "encore", "ici",
            "oui", "ok", "an", "and", "are", "at", "be", "but", "by", "can", "do", "for", "from", "has", "have", "i",
            "if", "in", "is", "it", "its", "my", "no", "not", "of", "or", "our", "so", "that", "the", "their",
            "them", "then", "there", "this", "to", "us", "was", "we", "were", "what", "when", "which", "who", "will",
            "with", "you", "your");

    /** Seuils de RG-0006, modifiables par paramètre. */
    public record Seuils(int motsMin, int partMin, int motsMax, int sessionsMin) {

        public static final Seuils PAR_DEFAUT = new Seuils(4, 60, 200, 2);
    }

    private final Set<String> motsVides;
    private final Seuils seuils;

    public InstructionsRepetees(Set<String> motsVides, Seuils seuils) {
        this.motsVides = Set.copyOf(motsVides);
        this.seuils = seuils;
    }

    /** Un prompt humain de la période et sa session. */
    public record Candidat(String session, Echange.Prompt prompt) implements Trace {

        @Override
        public Optional<String> idSession() {
            return Optional.of(session);
        }

        @Override
        public Instant moment() {
            return prompt.horodatage();
        }
    }

    /** Des prompts proches de celui qui a ouvert le groupe, dans l'ordre chronologique. */
    public record Groupe(List<Candidat> prompts) {

        public Groupe {
            prompts = List.copyOf(prompts);
        }
    }

    /** Les groupes formés autour d'un même prompt, jamais de proche en proche (Q5). */
    public List<Groupe> groupes(List<Candidat> candidats) {
        List<Candidat> ordonnes = candidats.stream()
                .sorted(Comparator.comparing((Candidat candidat) -> candidat.prompt().horodatage())
                        .thenComparing(Candidat::session))
                .toList();
        List<Groupe> groupes = new ArrayList<>();
        Set<Candidat> pris = new HashSet<>();
        for (int i = 0; i < ordonnes.size(); i++) {
            if (!pris.contains(ordonnes.get(i))) {
                List<Candidat> groupe = groupeOuvertPar(ordonnes.get(i), ordonnes.subList(i + 1, ordonnes.size()), pris);
                pris.addAll(groupe);
                assezDeSessions(groupe).ifPresent(groupes::add);
            }
        }
        return groupes;
    }

    /** Le groupe, s'il couvre au moins {@code sessionsMin} sessions. */
    private Optional<Groupe> assezDeSessions(List<Candidat> groupe) {
        long sessions = groupe.stream().map(Candidat::session).distinct().count();
        return sessions >= seuils.sessionsMin() ? Optional.of(new Groupe(groupe)) : Optional.empty();
    }

    /** L'ouvreur et les prompts suivants, encore libres, proches de lui. */
    private List<Candidat> groupeOuvertPar(Candidat ouvreur, List<Candidat> suivants, Set<Candidat> pris) {
        List<Candidat> groupe = new ArrayList<>(List.of(ouvreur));
        suivants.stream().filter(suivant -> !pris.contains(suivant)
                && proches(ouvreur.prompt().texte(), suivant.prompt().texte())).forEach(groupe::add);
        return groupe;
    }

    /** Deux prompts proches (Q6 : un contenu collé de plus de {@code motsMax} mots n'est pas comparé). */
    public boolean proches(String a, String b) {
        if (nombreDeMots(a) > seuils.motsMax() || nombreDeMots(b) > seuils.motsMax()) {
            return false;
        }
        Set<String> motsA = significatifs(a);
        Set<String> motsB = significatifs(b);
        if (motsA.size() < seuils.motsMin() || motsB.size() < seuils.motsMin()) {
            return false;
        }
        Set<String> communs = new HashSet<>(motsA);
        communs.retainAll(motsB);
        Set<String> tous = new HashSet<>(motsA);
        tous.addAll(motsB);
        // |A ∩ B| / |A ∪ B| ≥ part, en entiers pour que 60 % pile compte.
        return communs.size() * 100 >= seuils.partMin() * tous.size();
    }

    /** Tous les mots du texte, mots vides compris (seuil des contenus collés). */
    public int nombreDeMots(String texte) {
        return Normalisation.mots(texte).size();
    }

    /** Les mots distincts du texte, normalisés, hors mots vides. */
    public Set<String> significatifs(String texte) {
        Set<String> significatifs = new LinkedHashSet<>(Normalisation.mots(texte));
        significatifs.removeAll(motsVides);
        return significatifs;
    }
}
