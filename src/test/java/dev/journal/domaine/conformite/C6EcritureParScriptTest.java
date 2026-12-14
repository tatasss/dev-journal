package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class C6EcritureParScriptTest {

    private static final Instant DIX_HEURES = Instant.parse("2026-12-10T09:00:00Z");

    private static Action appel(String outil, String cible, Resultat resultat) {
        return new Action("S1", new Echange.AppelOutil(DIX_HEURES, Optional.empty(),
                new Position(Path.of("s.jsonl"), 3), "toolu_1", outil, cible), Optional.of(resultat),
                Optional.of(DIX_HEURES.plusSeconds(1)), DetailAppel.AUCUN);
    }

    @Test
    @DisplayName("conformite-RG-0011 : chaque appel Edit ou Write est une occasion respectée, réussi ou non")
    void edit_et_write() {
        List<Action> actions = List.of(appel("Edit", "docs/a.md", new Resultat.Reussi()),
                appel("Write", "docs/b.md", new Resultat.Erreur("x")),
                appel("Edit", "docs/c.md", new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"),
                        Optional.empty(), Optional.empty())));

        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(actions)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT, Verdict.RESPECT, Verdict.RESPECT);
    }

    private static Action shell(String commande, DetailAppel detail) {
        return new Action("S1", new Echange.AppelOutil(DIX_HEURES, Optional.empty(),
                new Position(Path.of("s.jsonl"), 3), "toolu_1", "Bash", commande),
                Optional.of(new Resultat.Reussi()), Optional.of(DIX_HEURES.plusSeconds(1)), detail);
    }

    private static Ecart ecartDe(String commande) {
        return C6EcritureParScript.PAR_DEFAUT.occasions(List.of(shell(commande, DetailAppel.AUCUN))).stream()
                .map(Occasion::ecart).flatMap(Optional::stream).findFirst().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "sed -i 's/a/b/' docs/x.md | sed -i | docs/x.md",
            "sed --in-place 's/a/b/' docs/x.md | sed -i | docs/x.md",
            "perl -i -pe 's/a/b/' docs/x.md | perl -i | docs/x.md"})
    @DisplayName("conformite-RG-0011 : sed -i, sed --in-place et perl -i donnent les formes sed -i et perl -i, fichier = dernier argument")
    void sed_et_perl(String commande, String forme, String fichier) {
        Ecart ecart = ecartDe(commande);

        assertThat(ecart.forme()).isEqualTo(forme);
        assertThat(ecart.fichiers()).containsExactly(fichier);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "cat > docs/f.md | cat > | docs/f.md",
            "echo x >> docs/f.md | echo > | docs/f.md",
            "'cat > /tmp/brouillon.md <<''EOF''\n# Titre\nEOF' | cat > | /tmp/brouillon.md"})
    @DisplayName("conformite-RG-0011 : cat > f, echo x >> f et cat > f <<'EOF' donnent la forme <programme> >, fichier = cible de la redirection")
    void redirections(String commande, String forme, String fichier) {
        Ecart ecart = ecartDe(commande.replace("\\n", "\n"));

        assertThat(ecart.forme()).isEqualTo(forme);
        assertThat(ecart.fichiers()).containsExactly(fichier);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ls 2>&1", "echo erreur >&2", "ls > /dev/null", "ls > $null", "ls > NUL",
            "ls 2>/dev/null"})
    @DisplayName("conformite-RG-0011 : 2>&1, >&2, > /dev/null, > $null, > NUL, 2>/dev/null ne sont pas des écritures")
    void redirections_sans_ecriture(String commande) {
        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(shell(commande, DetailAppel.AUCUN)))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '#', value = {
            "ls | tee docs/liste.txt # tee",
            "Set-Content -Path docs/f.md -Value x # Set-Content",
            "Add-Content docs/f.md x # Add-Content",
            "Get-Date | Out-File docs/date.txt # Out-File"})
    @DisplayName("conformite-RG-0011 : tee, Set-Content, Add-Content et Out-File sont reconnus")
    void tee_et_cmdlets(String commande, String forme) {
        assertThat(ecartDe(commande).forme()).isEqualTo(forme);
    }

    @ParameterizedTest
    @ValueSource(strings = {"python - <<'EOF'\nopen('a').write('b')\nEOF", "python3 - < s.py", "py -",
            "cat s.py | python"})
    @DisplayName("conformite-RG-0011 : python - <<'EOF', python3 -, py -, cat s.py | python : forme « python sur l'entrée standard », sans fichier")
    void python_sur_l_entree_standard(String commande) {
        Ecart ecart = ecartDe(commande);

        assertThat(ecart.forme()).isEqualTo("python sur l'entrée standard");
        assertThat(ecart.fichiers()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '#', value = {
            "rm docs/ancien.md # rm # docs/ancien.md",
            "rm -rf build/tmp docs/x # rm # build/tmp,docs/x",
            "cp -r a.md b.md # cp # a.md,b.md",
            "mv a.md b.md # mv # a.md,b.md",
            "mkdir -p docs/revues # mkdir # docs/revues"})
    @DisplayName("conformite-RG-0011 : rm, cp, mv, mkdir : forme du nom de la commande, fichiers = arguments non-options")
    void rm_cp_mv_mkdir(String commande, String forme, String fichiers) {
        Ecart ecart = ecartDe(commande);

        assertThat(ecart.forme()).isEqualTo(forme);
        assertThat(ecart.fichiers()).containsExactly(fichiers.split(","));
    }

    @Test
    @DisplayName("conformite-RG-0011 : python script.py qui modifie des fichiers relevés par Claude Code : forme python, fichiers relevés")
    void script_aux_fichiers_releves() {
        Action script = shell("python outils/renomme.py",
                DetailAppel.AUCUN.avecFichiersModifies(List.of(Path.of("src/Semaine.java"))));

        Ecart ecart = C6EcritureParScript.PAR_DEFAUT.occasions(List.of(script)).getFirst().ecart().orElseThrow();

        assertThat(ecart.forme()).isEqualTo("python");
        assertThat(ecart.fichiers()).containsExactly(Path.of("src/Semaine.java").toString());
    }

    @Test
    @DisplayName("conformite-RG-0011 : plusieurs formes dans une commande : une seule occasion, formes listées dans l'ordre")
    void plusieurs_formes() {
        List<Occasion> occasions = C6EcritureParScript.PAR_DEFAUT.occasions(List.of(
                shell("cat > docs/a.md <<'EOF'\nx\nEOF\nrm docs/b.md", DetailAppel.AUCUN)));

        assertThat(occasions).singleElement().satisfies(occasion -> {
            assertThat(occasion.ecart().orElseThrow().forme()).isEqualTo("cat >, rm");
            assertThat(occasion.ecart().orElseThrow().fichiers()).containsExactly("docs/a.md", "docs/b.md");
        });
    }

    @Test
    @DisplayName("conformite-RG-0011 : une commande sans forme d'écriture et sans fichier modifié relevé n'est pas une occasion")
    void commande_sans_ecriture() {
        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(shell("git status", DetailAppel.AUCUN))))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"sed -n 1,5p docs/x.md", "sed s/a/b/ docs/x.md", "perl -ne print docs/x.md"})
    @DisplayName("conformite-RG-0011 : sed ou perl sans -i ni --in-place n'écrit pas de fichier (ajouté en revue technique, conformite-TECH-06)")
    void sed_et_perl_sans_en_place(String commande) {
        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(shell(commande, DetailAppel.AUCUN)))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"python3 <<'EOF'\nopen('a').write('b')\nEOF", "cat s.py | python -u"})
    @DisplayName("conformite-RG-0011 : python sans argument -, lisant un heredoc ou un tube, avec ou sans option : python sur l'entrée standard (ajouté en revue technique, conformite-TECH-06)")
    void python_sans_tiret(String commande) {
        assertThat(ecartDe(commande).forme()).isEqualTo("python sur l'entrée standard");
    }

    @Test
    @DisplayName("conformite-RG-0011 : une commande refusée avec une forme d'écriture est une occasion")
    void commande_refusee() {
        Action refusee = new Action("S1", new Echange.AppelOutil(DIX_HEURES, Optional.empty(),
                new Position(Path.of("s.jsonl"), 3), "toolu_1", "Bash", "sed -i 's/a/b/' docs/x.md"),
                Optional.of(new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"), Optional.empty(),
                        Optional.empty())), Optional.of(DIX_HEURES.plusSeconds(1)), DetailAppel.AUCUN);

        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(refusee))).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
    }

    private static List<Verdict> verdicts(Action action) {
        return C6EcritureParScript.PAR_DEFAUT.occasions(List.of(action)).stream().map(Occasion::verdict).toList();
    }

    @Test
    @DisplayName("conformite-RG-0011 : git checkout -- f relevé comme modifiant f est une occasion respectée")
    void git_checkout_exempte() {
        assertThat(verdicts(shell("git checkout -- src/Semaine.java",
                DetailAppel.AUCUN.avecFichiersModifies(List.of(Path.of("src/Semaine.java"))))))
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0011 : mvnw clean qui modifie target/ est une occasion respectée")
    void mvnw_clean_exempte() {
        assertThat(verdicts(shell(".\\mvnw.cmd clean",
                DetailAppel.AUCUN.avecFichiersModifies(List.of(Path.of("target/classes/A.class"))))))
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0011 : git add f && sed -i 's/a/b/' g est un écart de forme sed -i (exemption par segment, Q-T2)")
    void exemption_par_segment() {
        assertThat(ecartDe("git add f && sed -i 's/a/b/' g").forme()).isEqualTo("sed -i");
    }

    @Test
    @DisplayName("conformite-RG-0011 : cd x && npm install > log.txt est une occasion respectée (segment exempté)")
    void segment_exempte() {
        assertThat(verdicts(shell("cd x && npm install > log.txt", DetailAppel.AUCUN)))
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0011 : une liste de programmes exemptés réglée remplace la liste par défaut")
    void programmes_exemptes_regles() {
        C6EcritureParScript regle = new C6EcritureParScript(List.of("make"));

        assertThat(regle.occasions(List.of(shell("make docs > build.log", DetailAppel.AUCUN),
                shell("git checkout -- src/Semaine.java",
                        DetailAppel.AUCUN.avecFichiersModifies(List.of(Path.of("src/Semaine.java")))))))
                .extracting(Occasion::verdict).containsExactly(Verdict.RESPECT, Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0011 : une forme absente de la liste réglée des formes actives n'est pas reconnue ; les autres le restent (ajouté en route)")
    void formes_desactivees() {
        C6EcritureParScript sansRmNiRedirection = new C6EcritureParScript(List.of("git"),
                List.of("sed -i", "perl -i", "tee", "python -", "python -c", "Set-Content", "Add-Content",
                        "Out-File", "cp", "mv", "mkdir"));

        assertThat(sansRmNiRedirection.occasions(List.of(shell("rm docs/ancien.md", DetailAppel.AUCUN),
                shell("echo x > docs/f.md", DetailAppel.AUCUN)))).isEmpty();
        assertThat(sansRmNiRedirection.occasions(List.of(shell("sed -i 's/a/b/' docs/x.md", DetailAppel.AUCUN))))
                .extracting(Occasion::verdict).containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0011 : les fichiers relevés par Claude Code passent avant les cibles lues dans la commande")
    void releves_avant_cibles() {
        Action sed = shell("sed -i 's/a/b/' docs/x.md", DetailAppel.AUCUN.avecFichiersModifies(
                List.of(Path.of("D:/dev/claude/dev-journal/docs/x.md"))));

        Ecart ecart = C6EcritureParScript.PAR_DEFAUT.occasions(List.of(sed)).getFirst().ecart().orElseThrow();

        assertThat(ecart.forme()).isEqualTo("sed -i");
        assertThat(ecart.fichiers()).containsExactly(Path.of("D:/dev/claude/dev-journal/docs/x.md").toString());
    }

    @Test
    @DisplayName("conformite-RG-0011 : python -c \"…\" donne la forme python -c")
    void python_c() {
        assertThat(ecartDe("python -c \"open('a.txt', 'w').write('b')\"").forme()).isEqualTo("python -c");
    }

    @ParameterizedTest
    @ValueSource(strings = {"grep \"a>b\" docs/f.md", "grep 'si x > 0' docs/f.md",
            "python3 -m outil <<'EOF'\nx > y\nEOF"})
    @DisplayName("conformite-RG-0011 : un > dans une chaîne ou dans le corps d'un heredoc n'est pas une écriture")
    void chevron_cite(String commande) {
        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(shell(commande, DetailAppel.AUCUN)))).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0011 : une commande dont Claude Code relève des fichiers modifiés est une occasion, sans forme reconnue")
    void fichiers_releves_sans_forme() {
        Action script = shell("python outils/renomme.py",
                DetailAppel.AUCUN.avecFichiersModifies(List.of(Path.of("src/Semaine.java"))));

        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(script))).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
    }
}
