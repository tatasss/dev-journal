package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProgrammeTest {

    @Test
    @DisplayName("recadrages-RG-0014 : le premier mot de la commande est le programme")
    void premier_mot() {
        assertThat(Programme.de("mvnw test -Dtest=X")).isEqualTo("mvnw");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : le chemin et l'extension .cmd, .exe, .bat, .ps1, .sh sont retirés ; une autre extension est gardée")
    void chemin_et_extension() {
        assertThat(Programme.de(".\\mvnw.cmd test")).isEqualTo("mvnw");
        assertThat(Programme.de("./mvnw verify")).isEqualTo("mvnw");
        assertThat(Programme.de("C:\\outils\\node.exe x.js")).isEqualTo("node");
        assertThat(Programme.de("build.bat")).isEqualTo("build");
        assertThat(Programme.de("./scripts/verifier.ps1")).isEqualTo("verifier");
        assertThat(Programme.de("/usr/local/bin/deployer.sh prod")).isEqualTo("deployer");
        assertThat(Programme.de("./script.py --vite")).isEqualTo("script.py");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un && collé à la commande suivante sépare quand même les segments (recadrages-TECH-04)")
    void separateur_colle() {
        assertThat(Programme.de("cd src &&mvnw test")).isEqualTo("mvnw");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un & isolé en fin de commande ne sépare rien (recadrages-TECH-04)")
    void esperluette_finale() {
        assertThat(Programme.de("mvnw test &")).isEqualTo("mvnw");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : la casse est gardée")
    void casse_gardee() {
        assertThat(Programme.de("Get-ChildItem -Recurse")).isEqualTo("Get-ChildItem");
        assertThat(Programme.de(".\\MVNW.CMD test")).isEqualTo("MVNW");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un premier mot entre guillemets est lu sans ses guillemets")
    void premier_mot_entre_guillemets() {
        assertThat(Programme.de("\"C:\\Program Files\\x\\y.exe\" --version")).isEqualTo("y");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : cd, cd /d, Set-Location, pushd suivis de &&, || ou ; sont sautés, même plusieurs à la suite")
    void changements_de_repertoire() {
        assertThat(Programme.de("cd src && git status")).isEqualTo("git");
        assertThat(Programme.de("cd /d D:\\dev || mvnw test")).isEqualTo("mvnw");
        assertThat(Programme.de("Set-Location D:\\dev; .\\mvnw.cmd verify")).isEqualTo("mvnw");
        assertThat(Programme.de("pushd src && cd .. ; cd x && npm test")).isEqualTo("npm");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : les mots NOM=valeur en tête de segment sont sautés")
    void affectations_en_tete() {
        assertThat(Programme.de("JAVA_HOME=/opt/jdk MAVEN_OPTS=\"-Xmx1g\" ./mvnw verify")).isEqualTo("mvnw");
        assertThat(Programme.de("cd src && LANG=C git status")).isEqualTo("git");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un segment PowerShell $nom = valeur ou $env:NOM = valeur dont la valeur est une constante est sauté")
    void affectations_powershell_constantes() {
        assertThat(Programme.de("$env:PYTHONIOENCODING=\"utf-8\"; python verifier.py")).isEqualTo("python");
        assertThat(Programme.de("$ErrorActionPreference = 'Stop'; git status")).isEqualTo("git");
        assertThat(Programme.de("$n = 3; $m = $n; $t = (Get-Date); npm test")).isEqualTo("npm");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : dans $nom = <commande>, le programme est le premier mot après =, avec ou sans espaces autour")
    void affectation_powershell_d_une_commande() {
        assertThat(Programme.de("$p = Start-Process notepad -PassThru")).isEqualTo("Start-Process");
        assertThat(Programme.de("$r=.\\mvnw.cmd test")).isEqualTo("mvnw");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un && ou un ; entre guillemets ne découpe pas la commande")
    void separateur_entre_guillemets() {
        assertThat(Programme.de("cd \"a && b\" && git log")).isEqualTo("git");
        assertThat(Programme.de("$m = 'x; y'; npm test")).isEqualTo("npm");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : une commande faite seulement de segments sautés a pour programme son premier mot")
    void seulement_des_segments_sautes() {
        assertThat(Programme.de("cd src && pushd docs")).isEqualTo("cd");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : une commande vide a pour programme « inconnu »")
    void commande_vide() {
        assertThat(Programme.de("   ")).isEqualTo("inconnu");
    }
}
