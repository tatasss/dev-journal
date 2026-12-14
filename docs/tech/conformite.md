# conformite — Cadrage technique

**Statut :** brouillon (D-0029 à reporter, revalidation demandée)
**Fiche fonctionnelle :** [features/conformite.md](../features/conformite.md) (validée)
**Décisions appliquées :** D-0001 à D-0029 ([decisions.md](../decisions.md)).

Porte aussi rapportHebdo-RG-0002 complétée (session en worktree rattachée au
dépôt principal, conformite Q4), réimplémentée sur `feat/conformite`.

## Architecture

Même hexagone (D-0001, D-0019). Les contrôles sont des règles métier : ils se
calculent dans le domaine, sur un modèle neutre des sessions et des commits.
L'adaptateur ne fait que traduire le format JSONL et la sortie de `git`.
Classes propres à conformite dans des sous-packages `conformite` (comme
D-0022 pour recadrages).

**Réutilisation de recadrages sans le modifier.** La lecture d'une session en
journal d'échanges (`LectureJournal`, `LectureResultat`, `JournalSession`,
`Echange`, `Resultat`) donne déjà ce dont conformite a besoin pour la plupart
des règles : prompts humains, appels d'outils avec leur commande ou leur
fichier, résultats (réussi, refus, échec de commande, erreur, interrompu),
positions, entrées reprises. Elle est **réutilisée telle quelle**. Ce qui
manque est lu à côté, dans les mêmes fichiers, par une lecture propre à
conformite qui produit un détail par appel d'outil (`DetailAppel`) ; les deux
sont réunis dans un `JournalConformite`. Ainsi aucun record de recadrages ne
change, ni ses tests. Les changements de fichiers existants sont limités et
listés dans D-0028 (proposée) et Q-T1.

```
domaine/conformite/     pur, aucune I/O
  JournalConformite                    JournalSession + détail de chaque appel (par id d'appel)
  DetailAppel                          branche, arrière-plan, échec caché, fichiers modifiés, fin de tâche
  CommandeShell                        texte actif d'une commande : segments, hors heredoc et chaînes (RG-0004, -0005, -0010, -0011)
  Action (scellé)                      Modification, LancementTests, CommandeCommit, CommandeAdd, EcritureShell
  Actions                              journal → actions datées et positionnées, appels dédoublonnés (RG-0012)
  LancementTests, Issue                reconnaissance et issue (RG-0004)
  CommitDuDepot                        commit git : hash, dates, message, fichiers, merge
  CommitsDeSession                     commandes de commit ↔ commits du dépôt ; sans dépôt, aucun (RG-0005, RG-0012, RG-0016)
  SessionExaminee                      projet, session citée, actions, commits de session, racine (D-0029)
  CalculDuBilan                        sessions examinées + commits des dépôts → Bilan : catalogue des contrôles,
                                       portée et période, C3 dédoublonné, contexte des écarts (D-0029)
  FichiersClasses                      fichier de test, fichier de code (RG-0006)
  Controle                             code C1…C6, nom, portée par défaut
  Portee                               contrôles appliqués à un projet (RG-0002)
  C1RougeAvantVert … C6EcritureParScript  un contrôle → ses occasions (RG-0006 à RG-0011)
  Occasion, Verdict, Ecart             occasion datée : respect / écart(forme) / indéterminée
  Taux                                 comptes et taux d'une case (RG-0003)
  Bilan                                contenu calculé, indépendant du format (RG-0013, RG-0014)
application/conformite/
  ProduireBilan                        lecture, ports git, sessions examinées, appel de CalculDuBilan, écriture, conservation
  SessionsDeLaPeriode                  sessions analysées et leur projet (RG-0001, RG-0002)
  ReglagesConformite                   paramètres (portées, motifs, listes, limite d'écarts)
  BilanProduit                         fichier, anciens supprimés, non supprimés
  port/SourceConformite                LectureConformite : journaux lisibles + nb de fichiers illisibles
  port/HistoriqueCommits               commits détaillés d'un dépôt, racine de la copie de travail
  port/MiseEnFormeBilan                Bilan → texte
  (DepotReleves de recadrages réutilisé, sous-dossier _conformite : D-0028)
presentation/cli/
  CommandeConformite                   dev-journal conformite [--semaines N] [--semaine AAAA-MM-JJ]
persistance/
  fichiers/FichiersDepotReleves        + sous-dossier en paramètre (D-0028)
  markdown/MarkdownBilan
source/
  sessions/JsonlSourceConformite       une lecture par fichier : LectureJournal + LectureDetails
  sessions/LectureDetails              détail de chaque appel (toolUseResult, gitBranch, notifications)
  git/GitCliCommits                    git log --all avec dates, message et fichiers
  git/GitCliHistorique                 racineDepot : dépôt principal d'un worktree (rapportHebdo-RG-0002)
  config/ConfigurationProperties       + réglages de conformite (D-0028)
```

Réutilisés sans changement : `Periode`, `Position`, `Reprises`,
`EntreesReprises`, `Programme`, `Masquage`, `Texte`, `NomsDesProjets`,
`NombreDeSemaines`, `RattachementProjet.projetDesigne`, `Semaine`,
`ReleveExistant`, `DepotReleves`. `domaine.conformite` dépend du domaine et
de `domaine.recadrages`, jamais l'inverse.

**Commande.** `dev-journal conformite [--semaines <N>] [--semaine <AAAA-MM-JJ>]`,
mêmes règles que `recadrages` : `--semaine` ramenée à la fin de sa semaine,
`--semaines` lu comme du texte par `NombreDeSemaines` (illisible, nul ou
négatif → 4 et un avertissement, RG-0001-CA-02). L'écran affiche les
avertissements, le nombre de bilans supprimés, puis le chemin du bilan en
dernière ligne. `programme` n'est pas touché (RG-0015).

## Matrice de couverture

| RG | Composants |
|---|---|
| RG-0001 Période | `Periode` ; `NombreDeSemaines` ; `CommandeConformite` ; `SessionsDeLaPeriode` (sessions analysées, plus ancien prompt) ; `Periode.semaineDe` (semaine d'une occasion) |
| RG-0002 Portée par projet | `Portee`, `Controle` ; `ReglagesConformite` ; `SessionsDeLaPeriode` (projet) ; `GitCliHistorique.racineDepot` (worktree → dépôt principal, rapportHebdo-RG-0002) |
| RG-0003 Taux | `Taux` ; `Bilan` (par semaine et période) |
| RG-0004 Lancement de tests | `CommandeShell`, `LancementTests`, `Issue` ; `LectureDetails` (échec caché, arrière-plan, fin de tâche) ; `ReglagesConformite` (motifs) |
| RG-0005 Commit de session | `CommandeShell` ; `CommitsDeSession` ; `GitCliCommits` (date de commit) |
| RG-0006 C1 | `FichiersClasses` ; `C1RougeAvantVert` ; `LectureDetails` (fichiers modifiés par une commande) ; `GitCliCommits` (fichiers du commit) ; `HistoriqueCommits.racineCopieDeTravail` |
| RG-0007 C2 | `C2CommitSurRouge` ; nombre de commandes de commit sans lancement dans `Bilan` |
| RG-0008 C3 | `C3FormatDuMessage` ; `GitCliCommits` (message complet, date d'auteur, merge) |
| RG-0009 C4 | `C4BranchePrincipale` ; `LectureDetails` (`gitBranch`) |
| RG-0010 C5 | `CommandeShell` ; `C5GitAddGlobal` |
| RG-0011 C6 | `CommandeShell`, `Programme` ; `C6EcritureParScript` ; `LectureDetails` (fichiers modifiés) |
| RG-0012 Recopies | `Actions` (dédoublonnage par id d'appel, session d'origine par `Reprises`) ; `CommitsDeSession` (un commit au plus une fois) ; dépôts lus une fois chacun |
| RG-0013 Contexte | `Ecart` ; `Masquage`, `Texte` (mêmes réglages que recadrages) ; `Bilan` (20 au plus, omis comptés) |
| RG-0014 Fichier | `FichiersDepotReleves` (`_conformite`) ; `MarkdownBilan` ; `ProduireBilan` (conservation) |
| RG-0015 Lancement | `CommandeConformite` seulement ; `LancementProgramme` inchangé |
| RG-0016 Tolérance | `JsonlSourceConformite` (via `LectureJsonl`, mêmes comptes) ; `Verdict.INDETERMINEE` partout où une information manque |

## Algorithmes et cas limites

**Lecture (RG-0004, RG-0009, RG-0011, RG-0016).** `JsonlSourceConformite` lit
chaque fichier principal une fois, avec `LectureJsonl.parcourir`, et donne
chaque entrée à `LectureJournal` (inchangée) et à `LectureDetails`.
`LectureDetails` retient, par id d'appel (`toolu_…`) :
- sur l'entrée `assistant` du `tool_use` : `gitBranch` (absent → inconnue ;
  `HEAD`, tête détachée, est une branche comme une autre) et
  `input.run_in_background` (vrai → arrière-plan) ;
- sur l'entrée `user` du `tool_result` (`toolUseResult`, objet) :
  `hiddenRunFailure` présent, quelle que soit sa valeur (`tests` ou `other`)
  → échec caché ; `backgroundTaskId` présent → arrière-plan ;
  `bashEditDiff.files[].filePath` → fichiers modifiés (chemins absolus,
  observé le 2026-12-13 ; un chemin relatif est résolu sur le `cwd` de
  l'entrée) ;
- sur une entrée `queue-operation` : la `<task-notification>` dont le
  `<tool-use-id>` est l'appel, et son `<status>` (`completed`, `failed`,
  `killed`…), la dernière lue l'emportant.
Le moment d'une commande est l'horodatage de l'entrée de son `tool_use` ; son
résultat, celui de l'entrée de son `tool_result`.

**Texte actif d'une commande (RG-0004, -0005, -0010, -0011 ; Q-T2).** Une
commande contient souvent du texte qui n'est pas exécuté : message de commit
(`git commit -m "fix: mvnw test"`), corps d'un heredoc qui écrit un document
parlant de `git add -A`. Toutes les reconnaissances portent donc sur le
**texte actif** calculé par `CommandeShell` :
1. corps des heredocs retirés : après `<<MOT`, `<<'MOT'`, `<<"MOT"`,
   `<<-MOT`, les lignes jusqu'à celle qui vaut `MOT` (espaces de tête permis
   avec `<<-`) ; la ligne d'ouverture est gardée ;
2. here-strings PowerShell retirées (`@'` … `'@`, `@"` … `"@`) ;
3. chaînes entre guillemets qui contiennent un blanc remplacées par `""` ;
   une chaîne sans blanc (`".\mvnw.cmd"`) est gardée sans ses guillemets ;
4. découpage en segments sur `&&`, `||`, `;`, `|` et fin de ligne, hors
   guillemets.
Le programme d'un segment suit recadrages-RG-0014 (`Programme`).

**Lancement de tests (RG-0004).** Un segment du texte actif qui correspond à
l'un des motifs, expressions régulières Java modifiables par paramètre. Par
défaut :
- `(^|[\s/\\])mvnw?(\.cmd)?\s(.*\s)?(test|verify)(\s|$)` ;
- `(^|[\s/\\])gradlew?(\.bat)?\s(.*\s)?test(\s|$)` ;
- `\bpytest\b`, `\bpython3?\s+-m\s+unittest\b`, `\bnpm\s+(run\s+)?test\b`,
  `\bvitest\b`, `\bjest\b`, `\bgo\s+test\b`, `\bcargo\s+test\b`,
  `\bdotnet\s+test\b`.
`test` doit être un mot entier : `test-compile` et `-Dtest=…` ne comptent
pas (RG-0004-CA-03). Un appel refusé (`Refus`) ou arrêté avant exécution par
Claude Code (`Erreur`, `<tool_use_error>`) n'est pas un lancement. Issue :
- `EchecCommande` (code non nul), ou échec caché → **en échec** ;
- arrière-plan : notification de fin `failed`, ou un code non nul → en
  échec ; sinon (dont `completed`, aucune notification) → **inconnue** ;
- `Interrompu` (`killed`, Échap) → inconnue ;
- `Erreur` sans code de sortie (délai dépassé…) → inconnue ;
- `Reussi` sans échec caché → **réussie** ;
- pas de résultat → inconnue.

**Commandes de commit et `git add` (RG-0005, RG-0010).** Un segment du texte
actif qui contient les mots `git commit` (ou `git.exe commit`, ou un chemin
qui se termine par `git`), à n'importe quelle place du segment ; idem
`git add`. Ainsi `GIT_EDITOR=true git commit` est reconnu ; `echo git add -A`
l'est aussi, faux positif rare accepté (conformite-TECH-10, choix de
l'utilisateur du 2026-12-14). `git -C x commit` n'est pas reconnu (non
observé ; la fiche dit « contient `git commit` »).

**Commits de session (RG-0005, RG-0012).** Pour chaque session dont le projet
a un dépôt : les commandes contenant `git commit` terminées par `Reussi`
(code 0, sans refus). Fenêtre : [moment de la commande − 1 s, moment du
résultat + 1 s], comparée à la **date de commit** (`%cI`) des commits du
dépôt, toutes branches, merges compris (un `git commit` qui conclut un merge
en crée un). Un commit ne peut être le commit de session que d'une seule
commande : les commandes sont traitées dans l'ordre de leur résultat, toutes
sessions confondues, et chacune prend les commits de sa fenêtre qui ne sont
pas déjà pris (Q-T3). Zéro commit → un commit de session sans identifiant.
Les commandes `git commit` d'une session dont le projet n'a pas de dépôt ne
créent pas de commit de session (RG-0016) ; elles restent des occasions de C2
et C4, qui portent sur la commande.

**Fenêtre d'une commande de commit (C1, C2).** Les actions de la session après
le résultat de la commande de commit réussie précédente (ou depuis le début
de la session) et avant la commande courante, dans l'ordre des positions dans
le fichier. Les appels recopiés d'une autre session n'en font pas partie
(RG-0012).

**Fichiers de test et de code (RG-0006).** Sur le chemin relatif à la racine
de la copie de travail, séparateurs ramenés à `/` : test si un segment de
dossier vaut `test`, `tests` ou `__tests__`, ou si le nom sans extension
finit par `Test`, `Tests` ou `IT`, ou si le nom contient `_test.`, `.test.`
ou `.spec.`, ou commence par `test_` ; code si l'extension est dans la liste
et que ce n'est pas un test. Les motifs de nom sont sensibles à la casse :
`SemaineTest.java` est un test, `Contest.java` non.

**C1 (RG-0006).** Pour chaque commit de session avec identifiant, de type non
exempté (type lu comme pour C3 ; un message sans type reconnu n'est pas
exempté) :
1. fichiers du commit (`git log --name-only`, relatifs à la racine du
   dépôt) ;
2. fichiers modifiés par Claude dans la fenêtre : `Edit` et `Write` dont le
   résultat est `Reussi` (un `Edit` en erreur ou refusé ne modifie rien), et
   fichiers de `bashEditDiff` ; chemins absolus rendus relatifs à la **racine
   de la copie de travail** de la session (`git rev-parse --show-toplevel`
   depuis le répertoire de lancement : le worktree lui-même, pas le dépôt
   principal), comparaison sans tenir compte de la casse (Windows) ;
3. occasion si l'intersection contient au moins un test et au moins un code ;
4. T = position de la première modification d'un test de l'intersection,
   K = celle du premier code. K < T → écart « code avant test ». Sinon,
   lancements dont l'appel est entre T et K : un en échec → respect ; aucun
   lancement → écart « aucun lancement entre test et code » ; sinon, s'il y
   en a d'issue inconnue → indéterminée (RG-0016 : l'inconnu pourrait être
   l'échec) ; sinon écart « lancement sans échec entre test et code ».
Un commit de session sans identifiant est une occasion indéterminée de C1,
comme la fiche le dit (3 commandes observées sur 306). Date de l'occasion :
le moment de la commande de commit.

**C2 (RG-0007).** Pour chaque commande de commit réussie : les lancements de
sa fenêtre ; aucun → pas d'occasion, comptée dans « commits sans lancement de
tests », sur la période seulement (conformite-TECH-11, choix de
l'utilisateur du 2026-12-14) ; sinon le dernier (par position de l'appel)
donne le verdict : en échec → écart, inconnue → indéterminée, réussie →
respect. Une commande qui lance les tests puis commite
(`mvnw test && git commit`) est un lancement puis un commit : son propre
lancement est le dernier de sa fenêtre, et elle délimite la fenêtre du
commit suivant (conformite-TECH-03, option (a) choisie par l'utilisateur le
2026-12-14).

**C3 (RG-0008).** Commits du dépôt de chaque projet analysé où C3 s'applique,
lus une fois par dépôt : non merge, date d'auteur dans la période, une ligne
du message qui commence par `Co-Authored-By:` suivie de `Claude` (casse
ignorée, comme le revert de recadrages). Première ligne :
`^([a-z]+): (.*\S.*)$` ; type absent, inconnu, ou avec portée (`feat(x):`) →
« type absent ou inconnu ». Sinon, si le type est dans la seconde liste et
qu'aucune ligne ne correspond à `^Refs: \S+` → « Refs absent ». Projet de
l'occasion : celui du dépôt.

**C4 (RG-0009).** Chaque commande de commit réussie : `gitBranch` de son appel
dans la liste des branches principales → écart ; absente → indéterminée.

**C5 (RG-0010).** Chaque appel shell (exécuté, refusé, en erreur ou
interrompu) dont le texte actif contient au moins un segment `git add` : une
occasion ; écart si un argument d'un de ces segments est exactement dans la
liste (`-A`, `--all`, `.`). `-Av` ou `./` ne le sont pas (liste modifiable).

**C6 (RG-0011).** Occasions :
- chaque appel `Edit` ou `Write`, quel que soit son résultat → respect ;
- chaque appel shell qui écrit un fichier : `bashEditDiff` non vide, ou une
  forme d'écriture reconnue dans un segment du texte actif, refusé ou non.
Formes par défaut (segment, programme au sens de `Programme`) :
`sed -i`/`sed --in-place`, `perl -i`, redirection `>`/`>>` vers un fichier
(pas `2>&1`, `>&2`, ni vers `/dev/null`, `$null`, `NUL`), `tee`, `python`,
`python3` ou `py` lisant l'entrée standard (`-`, `<<`, ou alimenté par un
tube) ou avec `-c`, `Set-Content`, `Add-Content`, `Out-File`, et `rm`, `cp`,
`mv`, `mkdir` (Q7, RG-0011-CA-04). Libellés : `sed -i`, `perl -i`,
`<programme> >` (`cat >`), `tee`, `python sur l'entrée standard`,
`python -c`, le nom de la commande pour les autres. Écriture relevée par
Claude Code sans forme reconnue (`python script.py`) : forme = programme du
premier segment.
Exemption (Q-T2) : un segment dont le programme est dans la liste exemptée
(`git`, `mvnw`, `mvn`, `gradlew`, `gradle`, `npm`, `npx`) ne donne pas de
forme ; une commande dont toutes les formes viennent de segments exemptés,
ou dont l'écriture n'est connue que par `bashEditDiff` et dont le premier
programme est exempté, est une occasion respectée (RG-0011-CA-02). Écart
sinon, une occasion par commande, avec toutes ses formes dans l'ordre.
Fichiers affichés : ceux de `bashEditDiff`, sinon les cibles lisibles des
formes (cible de la redirection, dernier argument de `sed -i`, arguments
non-options de `rm`, `cp`, `mv`, `mkdir`), sinon aucun.

**Appels recopiés (RG-0012).** `Reprises` (sur les ids d'entrée) dit si
l'entrée d'un appel est propre à la session ; un appel non propre est ignoré.
En plus, les appels sont dédoublonnés par id d'appel sur toutes les sessions,
le premier propre gardé : un même `toolu_…` sous deux `uuid` (non observé)
ne compte qu'une fois.

**Période et sessions (RG-0001).** Comme recadrages : `Periode`, sessions
dont un prompt humain propre est dans la période (`SessionsDeLaPeriode`,
même règle que `SessionsAnalysees` de recadrages, réécrite car ce dernier est
interne à son package). Occasion dans la période selon sa date ; semaine par
`Periode.semaineDe`. Plus ancien prompt humain des sessions analysées.

**Projet et portée (RG-0002).** `RattachementProjet.projetDesigne` sur le
répertoire de lancement, qui passe par `racineDepot`. `GitCliHistorique.racineDepot`
devient (rapportHebdo-RG-0002) : `git rev-parse --show-toplevel` ; si
`--absolute-git-dir` diffère de `--path-format=absolute --git-common-dir`, la
racine est un worktree supplémentaire, et le projet est le chemin de la
première entrée `worktree` de `git worktree list --porcelain` (le dépôt
principal). Conséquence à noter : rapportHebdo **et recadrages** rattachent
désormais une session en worktree au dépôt principal, recadrages passant par
la même règle. Portée : C5, C6 partout ; C1 à C4 seulement sur les projets
listés en activation ; chaque contrôle désactivable par projet, la
désactivation l'emportant. Un projet est désigné dans les réglages par son
chemin, ramené à sa racine de la même façon.

**Taux (RG-0003).** Déterminées = occasions − indéterminées ; taux =
(déterminées − écarts) / déterminées × 100, arrondi à l'unité la plus
proche, moitié vers le haut (`RoundingMode.HALF_UP`) ; 0 déterminée →
« sans occasion ». Un taux de 99,6 % s'affiche 100 % malgré un écart : la
case donne aussi le nombre d'écarts.

**Écarts listés (RG-0013).** Par contrôle, du plus récent au plus ancien
(date de l'occasion, puis id de session et ligne pour un ordre stable) ; au
plus `conformite.ecarts.max` (20), les autres comptés « N écarts omis ».
Masquage puis troncature comme recadrages (`Masquage`, `Texte`, réglage
`recadrages.extrait.caracteres`), appliqués à la commande, au message de
commit, au titre de session, aux chemins de fichiers modifiés.

**Format du bilan (RG-0014).** Proposition :

```markdown
# Bilan de conformité — 4 semaines se terminant le 2026-12-13

## Mode d'emploi

Ce bilan compte, pour chaque contrôle, les occasions où une règle s'applique et les écarts. Il ne juge pas.
Période : du 2026-11-15 11:00 au 2026-12-13 11:00. 12 sessions, 3 projets.
Plus ancien prompt humain trouvé : 2026-11-19 09:30.
Lecture : 2 lignes ignorées, aucun fichier illisible.
Détection mécanique : faux positifs possibles, à écarter à la lecture.
Masquage : 1 secret masqué.
Case du tableau : taux de respect · écarts / occasions (indéterminées).
Contrôles :
- C1 rouge avant vert — commit (hors refactor, docs, build, chore, test) qui touche un test et du code modifiés par Claude : un lancement de tests en échec doit séparer la première modification du test et celle du code. Projets : dev-journal.
- C2 pas de commit sur un rouge — … Un build rouge à cause des scénarios bout à bout compte comme écart (faux positif accepté).
- …
- C6 pas de fichier modifié par script — … Exemptés : git, mvnw, …. Projets : tous.

## Synthèse

| Contrôle | S. au 2026-11-22 | S. au 2026-11-29 | S. au 2026-12-06 | S. au 2026-12-13 | Période |
| --- | --- | --- | --- | --- | --- |
| C1 rouge avant vert | 50 % · 2 / 4 | sans occasion | … | … | 67 % · 3 / 10 (1) |
| C2 pas de commit sur un rouge | … |

## C1 rouge avant vert

| Semaine | Occasions | Écarts | Indéterminées | Taux |
| --- | ---: | ---: | ---: | ---: |
| au 2026-11-22 | 4 | 2 | 0 | 50 % |
| … |
| Période | 10 | 3 | 1 | 67 % |

Écarts (3) :

- 2026-12-08 10:15 · dev-journal · <titre> (`<id>`) · `<chemin du fichier>`, ligne 142 · code avant test · commit `abc1234` « feat: semaine du forfait »
  > **Fichiers :** test `src/test/java/SemaineTest.java` (ligne 120) ; code `src/main/java/Semaine.java` (ligne 98)
  > **Lancements :** `mvnw test` réussi (ligne 130)

## C2 pas de commit sur un rouge
…
Commits sans lancement de tests avant eux : 205 (information, pas une occasion).

## C3 format du message de commit
…
- 2026-12-08 10:15 · dev-journal · commit `abc1234` « Ajoute le calcul de la semaine » · type absent ou inconnu
```

Un contrôle sans occasion déterminée : ses chiffres, « sans occasion » en
taux, puis « Écarts : aucun ». Indéterminées affichées entre parenthèses
dans la synthèse seulement si non nulles. Nombres groupés à la française.
Information manquante : « inconnue » (branche, issue).

**Fichier (RG-0014).** `<dossier central>/rapports/_conformite/AAAA-MM-JJ-<N>s.md`,
écriture atomique et conservation comme recadrages (`FichiersDepotReleves`
avec le sous-dossier en paramètre, D-0028 ; `rapports.conservation.mois`).

**Réglages.** Le nombre de semaines est une option de la commande. Le reste
dans `config.properties`, chacun illisible → défaut + avertissement :
- `conformite.C1.projets` … `conformite.C4.projets` : chemins des projets
  où le contrôle est activé (vide par défaut) ;
- `conformite.C1.exclus` … `conformite.C6.exclus` : chemins où il est
  désactivé ;
- `conformite.tests.motifs`, `conformite.c1.types-exemptes`,
  `conformite.c1.extensions`, `conformite.c1.motifs-test`,
  `conformite.c3.types`, `conformite.c3.types-refs`,
  `conformite.c4.branches`, `conformite.c5.arguments`,
  `conformite.c6.formes`, `conformite.c6.programmes-exemptes`,
  `conformite.ecarts.max`.
`conformite.c6.formes` (choix de l'utilisateur, 2026-12-13) : les formes
actives, toutes par défaut ; une forme absente de la liste n'est pas
reconnue. Identifiants : `sed -i`, `perl -i`, `>` (redirection), `tee`,
`python -` (entrée standard), `python -c`, `Set-Content`, `Add-Content`,
`Out-File`, `rm`, `cp`, `mv`, `mkdir`. Une écriture relevée par Claude Code
sans forme reconnue reste une occasion.
Listes séparées par des virgules, remplaçant la liste par défaut ; motifs de
tests séparés par des retours à la ligne échappés (`\`) car une expression
peut contenir une virgule. Chemins écrits avec `/` : dans un fichier
`.properties`, `\` est un caractère d'échappement (`D:\dev` y devient
`D:dev`) ; le mode d'emploi du réglage le dit.
Motifs écrits concrètement (implémentation de RG-0006, 2026-12-13) : un
motif par ligne de la valeur, chaque ligne du fichier sauf la dernière finie
par `\n\` (`\n` sépare les motifs, `\` continue la valeur sur la ligne
suivante) ; une barre oblique inverse d'une expression est doublée
(`_it\\.rb$`).

**Performance.** Une lecture des sessions (~400 Mo, ~3 s). Par dépôt : un
`git log --all --name-only` (dev-journal : ~600 commits) et deux
`rev-parse` par session analysée.

## Stratégie de test

- TDD sur `domaine.conformite` (un test par forme de chaque contrôle,
  `CommandeShell` sur des commandes réelles anonymisées : heredoc, here-string,
  guillemets, tubes, PowerShell) ; règles du bilan sur `CalculDuBilan`,
  sans port (D-0029) ; `ProduireBilan` pour l'horloge, les ports et la
  conservation, ports simulés en mémoire, horloge injectée (D-0009).
- `LectureDetails` / `JsonlSourceConformite` sur des JSONL synthétiques :
  `hiddenRunFailure`, `bashEditDiff`, `backgroundTaskId`, notifications
  `completed`/`failed`/`killed`, `gitBranch` absent, appel recopié. Jamais de
  vraie session (règle 12).
- `GitCliCommits` et `racineDepot` sur des dépôts temporaires réels, worktree
  créé par `git worktree add` ; les tests existants de `GitCliHistorique`,
  `LectureJournal`, `FichiersDepotReleves` et `ConfigurationProperties`
  restent inchangés et verts.
- ArchUnit : les règles des packages parents couvrent `conformite` ; ajout :
  `domaine.recadrages` ne dépend pas de `domaine.conformite`.
- Scénarios : `src/test/resources/features/conformite.feature`, étapes dans
  `dev.journal.bout_a_bout` ; la session et le dépôt git synthétiques sont
  fabriqués par le code des étapes (heures de commit fixées par
  `GIT_COMMITTER_DATE`). rapportHebdo-RG-0002-CA-04 : scénario **ajouté**
  à `rapportHebdo.feature` (ajout pur, signalé), worktree réel.
- Scénarios en cours écartés du build RG par RG (D-0023).
- PIT à la revue technique sur `domaine.conformite` et
  `application.conformite`.

## Questions ouvertes

Une question non résolue bloque les RG qu'elle cite.

Toutes tranchées par l'utilisateur le 2026-12-13 : propositions acceptées.

- [x] **Q-T1** (toutes ; règle 13, hors périmètre de la fiche) : tranchée le
  2026-12-13 → ajouts aux fichiers partagés acceptés (D-0028). Détail : la fiche met
  hors périmètre « toute modification de rapportHebdo, de recadrages et de
  leurs fichiers », sauf rapportHebdo-RG-0002. Ce cadrage ne modifie aucun
  fichier de règle de recadrages, mais touche trois fichiers d'infrastructure
  partagés, par ajout et sans changement de comportement (D-0028) :
  `FichiersDepotReleves` (sous-dossier en paramètre, constructeur actuel
  gardé), `ConfigurationProperties` (clés de conformite), `Assemblage` et
  `DevJournal` (nouvelle commande) ; plus `GitCliHistorique.racineDepot`
  (accordé par Q4). Proposition : accepté, tests existants inchangés et
  verts. Alternative : dupliquer dépôt et lecture de configuration dans
  conformite (~150 lignes en double).
- [x] **Q-T2** (RG-0004, RG-0005, RG-0010, RG-0011) : tranchée le 2026-12-13
  → texte actif et exemption par segment, sans modifier la fiche (RG
  inchangées). Détail : la fiche dit « contient
  `git commit` », « contient l'un des motifs ». Lu littéralement, un message
  de commit ou un heredoc qui cite `mvnw test` ou `git add -A` serait une
  occasion. Proposition : reconnaître sur le **texte actif** (sans corps de
  heredoc ni chaînes contenant un blanc) et, pour C6, appliquer l'exemption
  **par segment** : `git add f && sed -i …` est un écart `sed -i`, alors
  que le programme de la commande entière (`git`) l'exempterait. Les deux
  précisent la fiche sans changer ses CA ; si tu préfères qu'elles y soient
  écrites, RG-0004, -0005, -0010 et -0011 repassent en brouillon.
- [x] **Q-T3** (RG-0005, RG-0012) : tranchée le 2026-12-13 → à la première
  commande dans l'ordre des résultats. Détail : un commit dans la fenêtre de deux
  commandes (deux sessions qui commitent dans la même seconde) ne revient
  qu'à une. Proposition : à la première commande dans l'ordre des résultats.
- [x] **Q-T4** (RG-0004) : tranchée le 2026-12-13 → proposition acceptée.
  Détail : issue d'un lancement non prévue par la fiche.
  Proposition : `hiddenRunFailure` de valeur `other` (2 observés) compte
  comme échec caché ; un résultat `Erreur` sans code de sortie (délai
  dépassé) donne une issue inconnue ; une notification `failed` d'une
  commande en arrière-plan dit un échec.
- [x] **Q-T5** (RG-0006) : tranchée le 2026-12-13 → indéterminée. Détail : quand, entre le test et le code, il y a des
  lancements réussis **et** d'issue inconnue, sans échec, la fiche dit écart
  « lancement sans échec » (pas « que des inconnus »), mais RG-0016 dit
  qu'une information manquante rend l'occasion indéterminée. Proposition :
  indéterminée (RG-0016).
- [x] **Q-T6** (RG-0011) : tranchée le 2026-12-13 → occasion respectée,
  lecture retenue. Détail : une commande exemptée qui écrit (`git checkout`,
  `mvnw` qui écrit `target/`) est-elle une occasion respectée (lecture
  retenue : « Occasion : … une commande shell qui écrit un fichier »), ou
  pas une occasion ? Le premier choix gonfle le taux de C6 avec des
  commandes qui ne tentaient rien.

## Historique

- 2026-12-13 : création, brouillon.
- 2026-12-13 : Q-T1 à Q-T6 tranchées par l'utilisateur (propositions
  acceptées). Cadrage et D-0028 restent en attente de validation par
  l'utilisateur.
- 2026-12-14 : revue technique ([revues/conformite-tech.md](../revues/conformite-tech.md)) ;
  décisions de l'utilisateur reportées : TECH-03 (option (a) : commande qui
  lance les tests puis commite, en C2), TECH-10 (`git commit` et `git add`
  reconnus partout dans un segment), TECH-11 (commits sans lancement sur la
  période seulement), TECH-12 (`ReglagesConformite` porte un
  `ReglagesDesControles`). Repassé en brouillon : à revalider par
  l'utilisateur.
