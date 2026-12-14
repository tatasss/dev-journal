# conformite — Revue technique

**Date :** 2026-12-14
**Branche / commit relu :** feat/conformite @ 93e7f90 (corrections jusqu'au commit de ce rapport, voir chaque constat)
**Outils :** au départ : build ✓ · tests ✓ (755) · scénarios 125/125 · ArchUnit ✓ · PMD ✓ · PIT 98 % sur `domaine` et `application` (733/749 tués ; dans conformite, 14 mutants non tués : 13 survivants, 1 sans couverture). Après corrections : build ✓ · tests ✓ (780, aucun désactivé) · scénarios 126/126 · ArchUnit ✓ · PMD ✓ · PIT 99 % (747/750 tués ; reste dans conformite le mutant équivalent de TECH-07)

Livrables relus : `git diff master...feat/conformite`, `docs/tech/conformite.md`,
`docs/decisions.md` (D-0028), `CLAUDE.md`, `docs/workflow.md`. La fiche
`docs/features/conformite.md`, la liste `docs/tests/conformite.md` et
`docs/session-format.md` ont été lues pour vérifier une RG, un test ou une
forme observée.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 4 | 0 | 0 | 0 |
| mineur | 8 | 1 | 0 | 0 |

Les constats bloquants et majeurs sont démontrés par un test rouge. Corrigés
directement en TDD : TECH-01, 02, 04, 05 (code), TECH-06, 08, 09 (tests ou
scénario ajoutés, verts dès l'écriture puisqu'ils fixent un comportement
existant). TECH-03 corrigé après la décision de l'utilisateur du
2026-12-14 (option (a)) ; sa preuve, commitée désactivée en attendant, est
réactivée. TECH-07, 10, 11 et 12 tranchés par l'utilisateur le 2026-12-14
(propositions acceptées) et appliqués ; le cadrage technique, corrigé en
conséquence, repasse en brouillon pour revalidation. TECH-13, relevé par
l'utilisateur après la revue, est corrigé selon D-0029 (retenue). Aucun
constat en attente.

Tests ajoutés : listés dans `docs/tests/conformite.md` avec la mention
« ajouté en revue technique » (ajout pur, 16 lignes). Scénario ajouté : un
second scénario de RG-0002-CA-01 (TECH-08), ajout pur. Aucun scénario ni
test existant n'a été modifié.

Points signalés par la session d'implémentation :
- branchement de `Assemblage` couvert par les seuls scénarios → TECH-09 ;
- étape « cette occasion est celle du projet » indirecte → TECH-08 ;
- scénario de RG-0012 rouge seulement si les deux filtres de `Actions` sont
  désactivés ensemble → chaque filtre a maintenant son test unitaire
  (TECH-06 : `Reprises.propre` tue un mutant survivant ; le filtre des
  identifiants déjà vus était déjà couvert par
  `ActionsTest.meme_appel_sous_deux_entrees`) ;
- `ReglagesDesControles` dans `Bilan` et accesseurs de C1 à C6 → TECH-12.

## Constats

### conformite-TECH-01 — La cible d'un outil qui n'est pas un shell est lue comme une commande

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `C1RougeAvantVert`, `C2CommitSurRouge`, `C4BranchePrincipale`, `C5GitAddGlobal`, `C6EcritureParScript`, `ProduireBilan.commitsDeSession` (`action.appel().cible()`) ; RG-0004, RG-0005, RG-0010, RG-0011
- **Constat :** les contrôles prenaient la cible de **tout** appel d'outil
  comme une commande shell. Or la cible d'un `Grep` est son motif, celle
  d'un `Read` son chemin (`LectureJournal.CIBLES`). Un `Grep` sur
  `git add -A` était un écart de C5 ; sur `x -> y` (lambda Java), un écart
  de C6 de forme `x >` sur le fichier `y` ; sur `git commit -m x`, une
  commande de commit (C2, C4, fenêtre de C1) ; sur `mvnw test`, un
  lancement de tests réussi. La fiche parle de « commande shell lancée par
  Claude » ; `docs/session-format.md` observe deux outils shell, `Bash` et
  `PowerShell`.
- **Preuve :** `OutilsNonShellTest` (4 rouges : occasions de C5, C6, C4 et C2
  produites par un `Grep`).
- **Décision :** corrigé (commit 94c92e3) : `Action.commande()` ne rend la
  cible que pour `Bash` et `PowerShell` ; tous les contrôles et
  `ProduireBilan` passent par elle.
- **Décision importante requise :** non

### conformite-TECH-02 — Un motif illisible en configuration fait échouer toutes les commandes

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `ConfigurationProperties.motifs` ; `Assemblage` (`new LancementTests`, `new FichiersClasses`) ; RG-0004, RG-0006
- **Constat :** une expression régulière invalide dans
  `conformite.tests.motifs` ou `conformite.c1.motifs-test` levait
  `PatternSyntaxException` dans le constructeur de `Assemblage`, que
  construisent **toutes** les commandes : `rapport`, `recadrages`,
  `conformite` et le lancement programmé (`programme`) échouaient. Le cadrage
  (« Réglages ») prévoit pour toute clé illisible le défaut et un
  avertissement.
- **Preuve :** `ConfigurationConformiteTest.motif_illisible` (rouge : la
  liste invalide est rendue) et `CommandeConformiteTest.motif_illisible`
  (rouge : code de sortie 1).
- **Décision :** corrigé (commit 2fe717e) : chaque motif est compilé à la
  lecture ; une expression invalide donne la liste par défaut et un
  avertissement qui cite la clé.
- **Décision importante requise :** non

### conformite-TECH-03 — Une commande « mvnw test && git commit » n'est pas lue comme un commit par C2

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `C2CommitSurRouge.analyser` ; RG-0007
- **Constat :** une commande reconnue comme lancement de tests n'est jamais
  examinée comme commande de commit (`if … else if`). Une commande
  `mvnw test && git commit -m "…"` réussie n'est donc ni une occasion de C2,
  ni comptée parmi les commits sans lancement, et **ne délimite pas** la
  fenêtre du commit suivant : celui-ci reprend un lancement antérieur à la
  commande, alors que RG-0007 ne compte que les lancements « depuis la
  commande de commit réussie précédente ». C1 et C4, eux, la traitent comme
  une commande de commit.
- **Preuve :** `C2CommitSurRougeTest.commit_enchaine_a_un_lancement_delimite_la_fenetre`,
  rouge (le dernier commit n'est pas compté sans lancement), commité
  désactivé (commit a847da6).
- **Décision :** corrigé (commit 6feb2ae), option (a) choisie par
  l'utilisateur le 2026-12-14 (« Option (a) proposée ») : la commande est un
  lancement puis un commit. Preuve réactivée comme premier rouge, plus un
  test (`commit_enchaine_juge_sur_son_lancement`, rouge : aucune occasion).
  RG-0007 et ses CA restent inchangés ; le cadrage (« C2 ») ne le dit pas
  encore.
- **Décision importante requise :** oui (tranchée) → ce que vaut, pour C2, le lancement
  contenu dans la commande de commit elle-même. (a) La commande est un
  lancement **puis** un commit : son lancement précède le commit ; occasion
  jugée sur lui (avec `&&`, un commit réussi suit un lancement réussi :
  respect ; avec `;`, l'échec caché éventuel donne un écart) ; la commande
  délimite la fenêtre — proposé. (b) La commande est un commit seulement :
  occasion jugée sur les lancements des commandes précédentes ; son propre
  lancement est ignoré ; elle délimite la fenêtre. (c) Laisser tel quel
  (contraire à RG-0007). (a) et (b) précisent RG-0007 sans changer ses CA ;
  si tu veux que ce soit écrit dans la fiche, RG-0007 repasse en brouillon.

### conformite-TECH-04 — Un chemin relatif de `bashEditDiff` n'est pas résolu sur le `cwd`

- **Gravité :** mineur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `LectureDetails.fichiersModifies` ; cadrage « Lecture » ; RG-0006, RG-0011
- **Constat :** le cadrage dit qu'un chemin relatif est « résolu sur le
  `cwd` de l'entrée » ; le code le gardait relatif, et C1 l'ignorait (il
  n'est pas sous la racine de la copie de travail). Forme non observée (les
  891 cas observés sont absolus).
- **Preuve :** `JsonlSourceConformiteTest.fichier_modifie_relatif` (rouge :
  chemin relatif rendu).
- **Décision :** corrigé (commit b4416b3).
- **Décision importante requise :** non

### conformite-TECH-05 — Une here-string bash `<<<` est lue comme un heredoc

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `CommandeShell.HEREDOC` ; RG-0004, RG-0010, RG-0011
- **Constat :** `grep x <<< mot` suivi d'une ligne `git add -A` : le motif
  `<<(-?)…` trouvait `<< mot` dans `<<<` et retirait la suite de la commande
  jusqu'à une ligne `mot`, qui ne vient jamais ; le `git add -A` disparaissait
  du texte actif.
- **Preuve :** `CommandeShellTest.here_string_bash` (rouge : segment
  `git add -A` absent).
- **Décision :** corrigé (commit 84c1da2) : `<<` ni précédé ni suivi de `<`.
- **Décision importante requise :** non

### conformite-TECH-06 — Mutants survivants : cas limites non testés

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `C6EcritureParScript.formeEnPlace` (l. 164),
  `surEntreeStandard` (l. 200-201) ; `C1RougeAvantVert.verdict` (l. 135) ;
  `Actions.de` (l. 36), `resultatDe` (l. 58, sans couverture) ;
  `C4BranchePrincipale.occasion` (l. 51) ; `C5GitAddGlobal.occasions`
  (l. 32) ; `ProduireBilan.produire` (l. 94), `bilan` (l. 159),
  `occasionsDeC3` (l. 180)
- **Constat :** 12 mutants non tués : `sed` ou `perl` sans `-i` (un
  `sed -n 1,5p f` deviendrait une écriture), python sans argument `-` ;
  test et code modifiés par une même commande ; session qui recopie lue la
  première (seul le filtre `Reprises.propre` garde alors l'appel dans sa
  session d'origine) ; dernier de deux résultats d'un appel ; commit cité
  par C4 parmi plusieurs ; appel shell sans commande ; portée de C2 pour les
  commits sans lancement ; portée de C3 ; résultat de `produire` sans
  semaine désignée. Le code était juste : les tests ne fixaient pas ces cas.
- **Preuve :** rapport PIT (mutants `SURVIVED` et `NO_COVERAGE`).
- **Décision :** corrigé (commit 344cc9c) : 13 tests ajoutés, verts dès
  l'écriture ; PIT confirme qu'ils tuent ces 12 mutants.
- **Décision importante requise :** non

### conformite-TECH-07 — Mutant équivalent : ordre des projets de C3

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `ProduireBilan.occasionsDeC3` (l. 181, tri des projets par chemin)
- **Constat :** le tri ne décide que du projet qui reçoit un commit présent
  dans deux dépôts différents sous le même hash (clone ou fork tous deux
  analysés), cas où l'occasion compte de toute façon une fois. Remplacer la
  clé de tri par `""` ne change aucun compte. Les mutants hors conformite
  (`Texte.limite`, `Resultat.Origine.libelle`, `Programme.segments`) sont
  ceux déjà acceptés en recadrages-TECH-09.
- **Preuve :** rapport PIT ; mutant équivalent par lecture.
- **Décision :** accepté par l'utilisateur le 2026-12-14 (« on prend les
  proposés ») : mutant équivalent, pas de test.
- **Décision importante requise :** non

### conformite-TECH-08 — L'étape « cette occasion est celle du projet » ne lit pas le projet de l'occasion

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `EtapesConformite.occasion_du_projet` ; scénario de RG-0002-CA-01
- **Constat :** l'étape vérifie que le mode d'emploi dit que C1 ne
  s'applique qu'à `dev-journal`. Avec « C1 compte 1 occasion », le scénario
  resterait vert si l'occasion comptée était celle de `emploie` et celle de
  `dev-journal` perdue : le bilan ne liste pas les occasions respectées.
- **Preuve :** lecture du code ; aucun test ne peut le montrer.
- **Décision :** corrigé (commit 1dae309, scénario ajouté, ajout pur, même CA,
  vert dès l'écriture puisque le comportement est juste) : les deux
  sessions font un écart « code avant test » ; le bilan compte 1 écart et le
  liste pour le projet `dev-journal`. Le scénario existant est gardé tel
  quel.
- **Décision importante requise :** non

### conformite-TECH-09 — Branchement des réglages dans `Assemblage` sans test

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `Assemblage` (construction de `ReglagesConformite`)
- **Constat :** les scénarios ne règlent que les portées. Une inversion de
  deux listes de même type (`typesC3` et `typesRefsC3`, `motifsTestC1` et
  `motifsTests`) compilerait et passerait tous les tests.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commit 177e0aa) : `CommandeConformiteTest.reglages_branches` règle
  chaque clé de `config.properties` et lit le mode d'emploi du bilan
  produit ; vert dès l'écriture.
- **Décision importante requise :** non

### conformite-TECH-10 — `git commit` et `git add` reconnus au milieu d'un segment

- **Gravité :** mineur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `CommandeShell.COMMIT`, `C5GitAddGlobal.GIT_ADD` (`find`, précédé d'un blanc ou d'un séparateur de chemin)
- **Constat :** le cadrage dit « un segment du texte actif dont les mots
  **commencent** par `git commit` ». Le code reconnaît `git commit` n'importe
  où dans le segment : `echo git add -A` est un écart de C5,
  `echo fait git commit` une commande de commit. Il reconnaît en revanche
  `GIT_EDITOR=true git commit` et `& git commit` (PowerShell), que la lecture
  stricte du cadrage écarterait.
- **Preuve :** non démontré (mineur).
- **Décision :** option (a) choisie par l'utilisateur le 2026-12-14 : code
  inchangé, cadrage corrigé (« Commandes de commit et `git add` »).
- **Décision importante requise :** oui (tranchée) → (a) garder la reconnaissance
  actuelle et corriger le cadrage — proposé : les faux positifs demandent
  `git commit` en clair hors chaîne, rare ; (b) ancrer au début du segment,
  chemin du programme permis, comme le cadrage le dit ; (c) passer par le
  programme du segment (`Programme`, recadrages-RG-0014), qui saute les
  affectations de variables.

### conformite-TECH-11 — Commits sans lancement par semaine calculés mais non affichés

- **Gravité :** mineur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `Bilan.commitsSansLancement(Semaine)` (jamais appelé hors tests) ; `MarkdownBilan.section`
- **Constat :** le cadrage (« C2 ») et la liste de tests prévoient le nombre
  de commits sans lancement « par semaine et sur la période » ; le bilan
  n'affiche que celui de la période. RG-0007 dit seulement « le bilan donne
  leur nombre à part ».
- **Preuve :** lecture du code.
- **Décision :** option (b) choisie par l'utilisateur le 2026-12-14 : calcul
  par semaine retiré (commit af31290, `refactor:`), l'assertion par semaine
  de `BilanTest.commits_sans_lancement` retirée avec lui, cadrage et liste
  des tests corrigés (ajout d'une ligne).
- **Décision importante requise :** oui (tranchée) → (a) afficher le nombre par semaine
  dans la section de C2 (une colonne de plus dans son tableau) ; (b) retirer
  le calcul par semaine et corriger le cadrage — proposé si le chiffre de la
  période suffit.

### conformite-TECH-12 — Constructeurs en cascade de `ReglagesConformite` et `Bilan`

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `ReglagesConformite` (8 constructeurs, contrôles dans l'ordre c5, c6, c4, c3, c1, c2), `Bilan` (7 constructeurs), `ReglagesDesControles`
- **Constat :** chaque RG a ajouté un paramètre et un constructeur de
  compatibilité pour garder les tests existants inchangés ; l'ordre des
  paramètres suit l'ordre d'implémentation, pas celui des contrôles. Le
  domaine `Bilan` porte aussi les six contrôles (`ReglagesDesControles`)
  pour que le mode d'emploi cite leurs réglages : acceptable, ce sont des
  valeurs immuables, sans I/O. Sans effet sur le comportement.
- **Preuve :** lecture du code.
- **Décision :** fait avec l'accord de l'utilisateur du 2026-12-14 (commit
  23aa7b4, `refactor:`) : `ReglagesConformite` porte un
  `ReglagesDesControles` (constructeur dans l'ordre C1 à C6, méthodes
  `avec(Cn)`) ; `Bilan` garde un constructeur court et des méthodes `avec…`.
  Les tests existants construisent ces objets autrement ; ce qu'ils
  vérifient ne change pas.
- **Décision importante requise :** oui (tranchée) → un refactor (un constructeur
  canonique dans l'ordre C1 à C6, fabriques de test) modifie la construction
  dans des tests existants sans changer ce qu'ils vérifient ; règle 5 :
  accord demandé. Proposition : le faire, commit `refactor:` séparé.

### conformite-TECH-13 — `ProduireBilan` applique des règles métier dans l'application

- **Gravité :** majeur
- **Catégorie :** conception
- **Localisation :** `application/conformite/ProduireBilan` (`bilan`,
  `commitsDeSession`, `occasionsDeC1`, `occasionsDeC3`, `occasionsDe`,
  `situee`) ; `ProduireBilanTest`
- **Constat :** relevé par l'utilisateur après la revue, le 2026-12-14.
  Le cas d'usage orchestre les ports, mais applique aussi des règles qui
  n'en demandent aucun :
  - le filtre de portée et de période (RG-0001, RG-0002) ;
  - la préparation des commits de session (RG-0005, RG-0016) ;
  - le dédoublonnage de C3 et le projet de son écart (RG-0008, RG-0012) ;
  - le contexte d'un écart (RG-0013) ;
  - les chiffres du mode d'emploi (RG-0016, RG-0007).

  Il connaît chaque contrôle par son nom et sait ce que chacun reçoit : un
  nouveau contrôle modifie le cas d'usage. La cause de fond est que le
  domaine n'a pas de notion de « ce qu'on sait d'une session analysée ».
  ArchUnit ne le voit pas : le sens des dépendances est respecté, c'est
  l'emplacement de la logique qui pose problème.
- **Preuve :** non démontré par un test (constat de conception, sans
  comportement faux) : lecture du code. Une trentaine de tests de
  `ProduireBilanTest` vérifient ces règles à travers le cas d'usage et ses
  faux ports.
- **Décision :** corrigé selon D-0029, retenue par l'utilisateur le
  2026-12-14, sur `feat/conformite` avant le merge de la PR #7. La liste
  des tests, avant et après, a été validée avant le code.
  - **Domaine** : `CommitsDeSession.de` (commandes de commit, sans dépôt),
    `SessionExaminee` et `CalculDuBilan`. `CalculDuBilan` porte le
    catalogue, la portée, la période, C3 dédoublonné, le contexte des
    écarts et les chiffres du mode d'emploi. Il dit aussi à l'application
    quand demander les commits du dépôt (C1, C3, C4) et la racine (C1).
  - **Application** : `ProduireBilan` lit, interroge git, construit les
    sessions examinées et écrit. Il ne cite plus aucun contrôle. Un dépôt
    est désormais lu une fois par projet, C3 compris (avant : deux fois
    pour un projet où C3 et C1 ou C4 s'appliquent).
  - **Tests** : 16 tests de `ProduireBilanTest` ont leur équivalent dans
    `CalculDuBilanTest` (15) et `CommitsDeSessionTest` (1), 14 restent ; 3
    nouveaux et 4 ajoutés en route. Deux de ces derniers, dans
    `ProduireBilanTest`, ont été écrits après que PIT a montré 4 mutants
    survivants dans `ProduireBilan` : la transmission des commits du dépôt
    à C3, et les appels à git là où rien ne les demande. Les tests verts dès
    l'écriture ont été rendus rouges en cassant le code, puis le code
    restauré ; pour ces deux-là, PIT montre les 4 mutants tués.
  - **Comportement** : inchangé. 126 scénarios verts à chaque étape.
  - **PIT** : 99 % (770/773 tués). Reste dans conformite le seul mutant
    équivalent de TECH-07, maintenant dans `CalculDuBilan`.
- **Décision importante requise :** oui (tranchée) → D-0029.

## Checklist sans constat

- **Exceptions** : fichier de session illisible ou verrouillé (compté,
  `LectureJsonl`) ; `git` absent ou répertoire hors dépôt (`GitCliCommits`
  et `GitCliHistorique` rendent vide, RG-0016) ; écriture atomique et
  conservation par `FichiersDepotReleves` (recadrages) ; changement d'heure
  (`Periode`, `Semaine` en dates locales) ; encodage (UTF-8 de `git log`
  forcé, `core.quotePath=false`) ; `toolUseResult` non objet, `files`
  illisible, notification incomplète (testés).
- **Hexagone** : `domaine.conformite` sans I/O ; la traduction du JSONL et
  de `git log` reste dans `LectureDetails` et `GitCliCommits` ; ArchUnit
  vert, `domaine.recadrages` ne dépend pas de `domaine.conformite`.
- **Décisions** : D-0028 respectée (lecture de recadrages réutilisée sans
  modification, deux ports, ajouts sans changement de comportement à
  `FichiersDepotReleves`, `ConfigurationProperties`, `Assemblage`,
  `DevJournal` ; tests existants de recadrages et rapportHebdo inchangés et
  verts) ; D-0012 (messages de commit), D-0013 et D-0021 (branche) ; D-0023
  (filtre d'étiquettes vide) ; D-0026 (PMD sans violation).
- **Hors périmètre** : `LancementProgramme` et la commande `programme` non
  modifiés (RG-0015) ; seule RG de rapportHebdo touchée : RG-0002
  (worktree), accordée par Q4, avec son scénario ajouté.
- **Étapes `Alors`** : chacune fait une assertion sur une ligne précise du
  bilan ou de l'écran ; aucune étape vide. Seule réserve : TECH-08.
