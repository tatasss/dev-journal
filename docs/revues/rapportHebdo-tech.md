# rapportHebdo — Revue technique

**Date :** 2026-12-09
**Branche / commit relu :** feat/rapportHebdo @ acbd52f (corrections jusqu'à 0ad6402, voir chaque constat)
**Outils :** au départ : build ✓ · tests ✓ (169) · scénarios 28/28 · ArchUnit ✓ · PIT 100 % (73/73, lignes 156/156). Après corrections : build ✓ · tests ✓ (208, aucun désactivé) · scénarios 32/32 · ArchUnit ✓ · PIT 100 % (77/77 mutants tués, lignes 173/173, `domaine` et `application`)

Livrables relus : `git diff main...feat/rapportHebdo`, `docs/tech/rapportHebdo.md`,
`docs/decisions.md`, `CLAUDE.md`.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 6 | 1 | 0 | 0 |
| mineur | 7 | 1 | 0 | 0 |

Aucun mutant survivant : aucun constat `test-faible` issu de PIT. PIT ne
porte que sur `domaine` et `application` (D-0014) ; les adaptateurs, où se
trouvent presque tous les constats ci-dessous, n'y sont pas soumis.

Les preuves rouges des constats en attente de décision ont été commitées
désactivées (`@Disabled("rapportHebdo-TECH-NN : …")`). Toutes ont été
réactivées comme premier rouge de leur correction ; il n'en reste aucune.

Les constats TECH-04, TECH-05 et TECH-06 ont renvoyé RG-0010, RG-0009 et
RG-0011 à l'étape 1 : RG complétées, validées par l'utilisateur, puis
implémentées en TDD. Deux scénarios ont été ajoutés avec son accord
(RG-0009-CA-02, RG-0011-CA-03) ; RG-0010-CA-04 est couvert par un test
unitaire, exception consignée au cadrage technique.

## Constats

### rapportHebdo-TECH-01 — `--projet` relatif hors dépôt git : rapport vide

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `CommandeRapport.java:32`, `RattachementProjet.java:25` ; RG-0002
- **Constat :** le chemin donné à `--projet` est utilisé tel quel. Dans un
  dépôt git, `git rev-parse` le rend absolu ; hors dépôt, il reste relatif et
  n'égale jamais le répertoire de lancement (absolu) des sessions : le rapport
  ne liste aucune session, sans message. Par lecture du code (non testé) :
  avec `--projet .`, le sous-dossier s'appelle `.`, le rapport est donc écrit
  directement dans `rapports/` et le registre reçoit la clé `.`.
- **Preuve :** `DevJournalTest.projet_designe_par_un_chemin_relatif`
  (rouge : `## Sessions (0)` avec `--projet ..`). Une première preuve au
  niveau de l'application (`RattachementProjetTest`, désactivée) a été
  retirée, puisque la correction a été placée dans l'adaptateur.
- **Décision :** corrigé (commit 3f1cf44), selon l'option (a) choisie par
  l'utilisateur le 2026-12-09. Le chemin est rendu absolu et normalisé dans
  `CommandeRapport`. La preuve suppose que le parent du dossier du build n'est
  pas dans un dépôt git.
- **Décision importante requise :** oui, sur la façon de prouver (tranchée). Le bon
  endroit pour corriger est l'adaptateur d'entrée (`CommandeRapport` :
  `projet.toAbsolutePath().normalize()`). Normaliser dans `RattachementProjet`
  casserait 14 tests gelés de `ProduireRapportTest`, qui désignent leurs projets
  par des chemins relatifs. Or la preuve au niveau CLI demande un répertoire
  hors dépôt joignable par un chemin relatif depuis le dossier du build (par
  exemple `--projet ..`), donc un test dépendant de la machine. Options :
  (a) correction dans `CommandeRapport`, preuve par `DevJournalTest` avec
  `--projet ..` (suppose que le parent du dépôt n'est pas un dépôt git) ;
  (b) extraire la conversion de l'option dans un convertisseur picocli testé
  seul ; (c) accepter tel quel.

### rapportHebdo-TECH-02 — Même projet avec une autre casse : deux sous-dossiers

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `FichiersDepotRapports.java:92` (`nom`) ; RG-0010
- **Constat :** le registre comparait les chemins comme des chaînes. Pour un
  projet hors dépôt git (par exemple `D:\dev\claude`, 11 sessions),
  `--projet d:\dev\claude` recevait un second nom (`dev-claude`) enregistré
  pour toujours : les rapports du projet se retrouvaient séparés, ce que
  RG-0010 interdit. Pour un dépôt git, `git rev-parse` rend déjà la casse du
  disque.
- **Preuve :** `FichiersDepotRapportsTest.meme_projet_avec_une_autre_casse`
  (rouge : `dev-claude` au lieu de `claude`).
- **Décision :** corrigé (commit 6a8df34) : les clés du registre sont
  comparées comme des `Path`, donc sans tenir compte de la casse sous Windows.
- **Décision importante requise :** non

### rapportHebdo-TECH-03 — Configuration enregistrée en ANSI : toute commande échoue

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `ConfigurationProperties.java` (`lire`) ; Q8
- **Constat :** un octet qui n'est pas de l'UTF-8 (par exemple un accent dans
  un commentaire d'un fichier enregistré en ANSI) levait
  `MalformedInputException` : `rapport`, `programme` et `planification`
  échouaient tous.
- **Preuve :** `ConfigurationPropertiesTest.fichier_enregistre_en_ansi` (rouge).
- **Décision :** corrigé (commit c901db3) : décodage tolérant (U+FFFD), comme
  pour les sessions ; une valeur touchée devient illisible et suit Q8 (valeur
  par défaut et avertissement).
- **Décision importante requise :** non

### rapportHebdo-TECH-04 — Projet à la racine d'un lecteur : `NullPointerException`

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `FichiersDepotRapports.java:100` ; RG-0010
- **Constat :** une session lancée depuis `D:\` (hors dépôt git) donne le
  projet `D:\`, dont `getFileName()` est `null`. L'attribution du nom lève une
  `NullPointerException`, ce qui fait échouer tout `programme` tant que cette
  session reste dans la durée de conservation, pour tous les projets.
- **Preuve :** `FichiersDepotRapportsTest.projet_a_la_racine_d_un_lecteur`
  (rouge : NPE), désactivé.
- **Décision :** corrigé (commit 235ba36, refactor b8fc632), option choisie
  par l'utilisateur le 2026-12-09 : sous-dossier `d`. RG-0010 a été complétée
  (CA-04) et validée, puis implémentée. La preuve, réactivée, vérifie
  maintenant le sous-dossier `d` lui-même.
- **Décision importante requise :** oui (tranchée). RG-0010 ne dit pas comment nommer le
  sous-dossier d'un projet qui est la racine d'un lecteur. Proposition :
  `d`, la lettre du lecteur en minuscule, comme pour les préfixes. RG-0010
  serait alors complétée et repasserait en `brouillon` (étape 1). Autre
  option : ne rattacher à aucun projet une session lancée depuis une racine.

### rapportHebdo-TECH-05 — Fichier de session verrouillé ou illisible : le rapport échoue

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `JsonlSourceSessions.java:187` ; RG-0009, RG-0012
- **Constat :** un seul fichier `.jsonl` illisible (verrou d'un autre
  programme, droits) lève `UncheckedIOException` : `rapport` échoue, et
  `programme` ne produit aucun rapport, quel que soit le projet. Le point
  figurait déjà au cadrage (« hors RG-0009, pour la revue technique »).
- **Preuve :** `JsonlSourceSessionsTest.session_verrouillee` (rouge : la
  session lisible n'est pas rendue), désactivé.
- **Décision :** corrigé (commits 248f6bf à dfe6f08), option (a) choisie par
  l'utilisateur le 2026-12-09. RG-0009 a été complétée (CA-02) et validée,
  puis implémentée. Le port `SourceSessions` rend un `LectureSessions` ; le
  rapport signale « N fichiers de session illisibles ».
- **Décision importante requise :** oui, fonctionnelle (tranchée). (a) Sauter le fichier
  et le signaler dans « Lecture des sessions » (par exemple « 1 fichier de
  session illisible »), ce qui complète RG-0009, qui repasse en `brouillon` ;
  (b) le sauter sans rien dire ; (c) garder l'échec, avec un message clair.

### rapportHebdo-TECH-06 — Ancien rapport verrouillé : la conservation fait échouer la production

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `FichiersDepotRapports.java:85`, `ProduireRapport.java:79` ; RG-0011
- **Constat :** un ancien rapport ouvert dans un programme qui en bloque la
  suppression lève `UncheckedIOException` une fois le nouveau rapport écrit.
  La commande échoue alors avec une trace, et `programme` s'arrête avant les
  semaines et projets suivants. Le point figurait déjà au cadrage.
- **Preuve :** `FichiersDepotRapportsTest.ancien_rapport_ouvert_ailleurs`
  (rouge : « le fichier est utilisé par un autre processus »), désactivé.
- **Décision :** corrigé (commits 37e015b à bbf7444), option (a) choisie par
  l'utilisateur le 2026-12-09. RG-0011 a été complétée (CA-03) et validée,
  puis implémentée. `DepotRapports.supprimer` rend `false` quand la
  suppression est empêchée ; l'écran indique « N anciens rapports n'ont pas pu
  être supprimés » avant le chemin.
- **Décision importante requise :** oui, fonctionnelle, car l'écran change (tranchée).
  (a) Ignorer la suppression ratée et l'afficher (« 1 ancien rapport n'a pas
  pu être supprimé »), puis réessayer à la prochaine production ; RG-0011
  serait complétée. (b) L'ignorer sans rien dire.

### rapportHebdo-TECH-07 — Écriture interrompue : rapport tronqué jamais refait

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `FichiersDepotRapports.java:44` (`ecrire`), `:131` (`ecrireRegistre`) ; RG-0010, RG-0012
- **Constat :** les fichiers sont écrits en place. Une coupure (veille, arrêt,
  disque plein) laisse un rapport tronqué, que `programme` ne refera jamais,
  puisque RG-0012 ne reproduit pas un rapport existant. Un registre tronqué
  ferait réattribuer les noms.
- **Preuve :** non démontré (une interruption d'écriture ne se provoque pas
  de façon fiable dans un test).
- **Décision :** corrigé (commit e07d515), sans test rouge : exception au TDD
  acceptée par l'utilisateur le 2026-12-09. Le rapport et le registre sont
  écrits dans un fichier temporaire du même dossier, puis déplacés de façon
  atomique. Les tests existants de réécriture et du registre restent verts.
- **Décision importante requise :** non sur le fond. Proposition : écrire
  dans un fichier temporaire du même dossier, puis
  `Files.move(ATOMIC_MOVE, REPLACE_EXISTING)`, ce qui ne change rien de
  visible. Faute de rouge, cette correction ne peut pas suivre le TDD : à
  accepter comme telle, ou à reporter.

### rapportHebdo-TECH-08 — Rattrapage : toutes les sessions relues à chaque production

- **Gravité :** majeur
- **Catégorie :** autre (performance : catégorie manquante)
- **Localisation :** `LancementProgramme.java:41,48`, `ProduireRapport.java:54`, `RattachementProjet.java:31,47`, `GitCliHistorique.java:28`
- **Constat :** chaque `produire` relit tous les fichiers de session
  (~345 Mo aujourd'hui) et lance un `git rev-parse` par session. Un rattrapage
  de 13 semaines × 6 projets représente jusqu'à 78 relectures complètes et
  environ 78 × 61 processus `git`. Le point était déjà noté au cadrage.
- **Preuve :** non démontré (pas de seuil de durée défini ; un test qui
  compterait les lectures vérifierait l'implémentation, pas le comportement).
- **Décision :** accepté par l'utilisateur le 2026-12-09, après mesure en
  recette (`docs/revues/rapportHebdo-fonc.md`) : environ 3,2 s par rapport
  pour 381 Mo de sessions, 32 s pour le premier lancement (10 rapports),
  10 à 15 s attendues par lancement hebdomadaire. La durée lui convient ;
  aucun pattern n'est ajouté.
- **Décision importante requise :** oui, technique (pattern). (a) Mémoriser,
  pour une exécution, les sessions lues et les racines git (décorateur de
  `SourceSessions` et `HistoriqueGit` posé dans `Assemblage`, sans toucher
  aux ports) ; (b) faire passer à `ProduireRapport` les sessions déjà lues
  par `LancementProgramme` (signature du cas d'usage modifiée) ; (c) mesurer
  d'abord sur les vraies données, en recette.

### rapportHebdo-TECH-09 — Saut des fichiers par date de modification non implémenté

- **Gravité :** mineur
- **Catégorie :** decision-non-respectee
- **Localisation :** `JsonlSourceSessions.java:58` ; cadrage, section « Performance »
- **Constat :** le cadrage prévoit qu'« un fichier dont la date de dernière
  modification est antérieure au début de la semaine est sauté sans être
  lu ». Le port `SourceSessions.sessions()` ne reçoit aucune borne, donc
  aucun fichier n'est sauté.
- **Preuve :** lecture du code.
- **Décision :** accepté par l'utilisateur le 2026-12-09, après la mesure de
  la recette (TECH-08 accepté) : la phrase est retirée du cadrage, qui décrit
  maintenant la relecture complète ; le port reste sans borne.
- **Décision importante requise :** oui. Il faudrait donner une borne au
  port (contrat modifié), ou retirer la phrase du cadrage. À trancher avec
  TECH-08.

### rapportHebdo-TECH-10 — `planification` tait les paramètres illisibles

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `CommandePlanification.java:33`
- **Constat :** avec `semaine.reset.jour=lundy`, la tâche est installée le
  dimanche sans que l'utilisateur le sache. Le cadrage l'a choisi pour ne pas
  casser le script, mais les avertissements pourraient être affichés en
  lignes de commentaire PowerShell (`# Paramètre … illisible …`), que le
  script ignore.
- **Preuve :** lecture du code (comportement décrit au cadrage).
- **Décision :** corrigé (commits 5a15e5a à 5637db3), option choisie par
  l'utilisateur le 2026-12-09 : avertissements en lignes de commentaire
  PowerShell en tête du script. En route : `Properties` traduit `\n` dans une
  valeur, et la suite d'une valeur illisible serait devenue une ligne
  PowerShell exécutée ; le saut de ligne est remplacé par une espace (test
  `saut_de_ligne_reste_en_commentaire`, vu rouge).
- **Décision importante requise :** oui (affichage modifié, choix du cadrage
  revu ; tranchée).

### rapportHebdo-TECH-11 — Accents mal affichés dans la console Windows

- **Gravité :** mineur
- **Catégorie :** autre (encodage)
- **Localisation :** `DevJournal.java:19`
- **Constat (corrigé le 2026-12-09) :** le constat initial était surestimé.
  Il affirmait que tout l'écran était écrit en UTF-8. En réalité, les
  messages de l'application (« supprimé », avertissements, script de
  `planification`) passent par `System.out`, que le JDK encode déjà dans la
  page de code de la console (`stdout.encoding`). Seuls les textes de
  picocli (aide, erreurs d'options) étaient forcés en UTF-8, donc mal
  accentués dans la console. Reste vrai : un caractère absent de la page de
  code de la console (hors alphabet latin) ne peut pas s'y afficher, quel
  que soit l'encodage choisi.
- **Preuve :** `DevJournalTest.aide_dans_l_encodage_de_l_ecran` (rouge :
  « RÃ©pertoire » sur un écran en ISO-8859-1).
- **Décision :** corrigé (commit e1ea133). L'aide et les erreurs de picocli
  suivent l'encodage de l'écran, comme le reste. L'option (a) avait été
  retenue par l'utilisateur avec une décision D-0018 à proposer ; elle s'est
  réduite à aligner picocli sur `System.out`, sans nouvelle bibliothèque, port
  ni pattern, donc sans D-0018.
- **Décision importante requise :** non (après correction du constat).

### rapportHebdo-TECH-12 — Étape « affichée sous le titre » : le nom de la session n'est pas vérifié

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `EtapesRapportHebdo.java:472` (`affichee_sous_le_titre`)
- **Constat :** l'étape ignore son paramètre `nom`. Elle vérifie seulement
  que le rapport a une seule session et que sa ligne commence par le titre.
  Elle reste juste tant que chaque scénario n'a qu'une session, mais
  n'établit pas que c'est la session nommée qui porte ce titre.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commit c27a26d), option choisie par l'utilisateur
  le 2026-12-09. L'étape vérifie aussi que la ligne ne commence pas par
  l'identifiant court de la session nommée ; le `.feature` n'est pas touché.
- **Décision importante requise :** non

### rapportHebdo-TECH-13 — Titre de session sur plusieurs lignes : liste markdown cassée

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `MarkdownMiseEnForme.java:34` ; RG-0007
- **Constat :** un titre (`customTitle`, `aiTitle`) contenant un saut de
  ligne est recopié tel quel et coupe la ligne de la session. Ce cas n'a pas
  été observé.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commits 01a3e15 à 564651a), option choisie par
  l'utilisateur le 2026-12-09 : chaque saut de ligne devient une espace.
  RG-0007 complétée (CA-02), validée, puis implémentée.
- **Décision importante requise :** oui, mineure (affichage d'un titre ; tranchée)

### rapportHebdo-TECH-14 — Collision épuisée : nom attribué en double

- **Gravité :** mineur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `FichiersDepotRapports.java:101` ; RG-0010
- **Constat :** si le nom reste pris une fois tous les parents épuisés (par
  exemple `D:\api` quand `d-api` est déjà attribué), la boucle s'arrête et
  attribue quand même ce nom : deux projets partagent alors un sous-dossier.
  RG-0010 ne dit pas quoi faire dans ce cas.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commits c38522a, ff45204), option choisie par
  l'utilisateur le 2026-12-09 : plus petit suffixe numérique libre en dernier
  recours (`d-api-2`). RG-0010 complétée (CA-05), validée, puis implémentée ;
  CA-05 couvert par tests unitaires (exception consignée au cadrage).
- **Décision importante requise :** oui (règle à compléter ; tranchée)

### rapportHebdo-TECH-15 — Échec de `programme` invisible, projets suivants abandonnés

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `CommandeProgramme.java:20`, `LancementProgramme.java:45`
- **Constat :** lancée par la tâche planifiée, sans console, une exception
  (TECH-04 à 06, dossier central inaccessible, disque plein) n'est vue de
  personne. Elle interrompt aussi tous les rapports restants du lancement.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commits 0539d1a à abc4078), option choisie par
  l'utilisateur le 2026-12-09 : isoler chaque échec et l'écrire dans
  `<dossier central>/journal.txt`. RG-0012 complétée (CA-04), validée, puis
  implémentée selon D-0018 (retenue).
- **Décision importante requise :** oui (comportement visible, nouveau
  fichier ; tranchée)

## Points de la checklist vérifiés sans constat

- **`git` absent, répertoire disparu, pas un dépôt** : `GitCliHistorique` rend
  vide sans erreur (RG-0008 « pas de dépôt git »), testé.
- **Changement d'heure** : bornes calculées en `ZonedDateTime` local, semaines
  de 167 h et 169 h testées (`SemaineTest`) ; un reset placé dans le trou du
  printemps est décalé de la même façon partout.
- **Encodage des sessions et des commits** : décodage UTF-8 tolérant ;
  `i18n.logOutputEncoding=UTF-8` pour `git log`.
- **Entrée inattendue dans les sessions** : RG-0009 (ligne invalide, non-objet,
  horodatage ou `cwd` illisible), testée.
- **Hexagone au-delà d'ArchUnit** : aucune règle métier hors place. Le nommage
  des sous-dossiers (RG-0010) est dans `FichiersDepotRapports`, comme le
  prévoit la matrice du cadrage ; aucun `now()` sans horloge (D-0009).
- **Décisions** : D-0002 (arbre Jackson), D-0003 (`git log --all`), D-0004,
  D-0005, D-0007, D-0009, D-0011, D-0015, D-0016, D-0017 respectées, hors
  TECH-09 (cadrage).
- **Hors périmètre** : sous-agents exclus (profondeur 2), pas de recalcul du
  coût, `hasUnknownModelCost` inexploité, aucun appel de modèle.
- **Étapes `Alors`** : toutes vérifient quelque chose, hors TECH-12.

---

# Revue technique de RG-0013 (entrées reprises)

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ 4b7af14 (`git diff master...feat/recadrages`, de 246e8eb à 4b7af14 ; corrections jusqu'à 37c7666)
**Outils :** au départ : build ✓ · tests ✓ (232) · scénarios 36/36 · ArchUnit ✓ · `LivraisonIT` ✓ · PIT 95 % (95/100, 5 survivants, tous dans `EntreesReprises.origine` ; lignes 208/208). Après corrections : build ✓ · tests ✓ (236) · scénarios 36/36 · ArchUnit ✓ · `LivraisonIT` ✓ · PIT 100 % (102/102, lignes 213/213)

Livrables relus : le diff, `docs/tech/rapportHebdo.md` (section « Entrées
reprises » et matrice), `docs/tests/rapportHebdo.md`, `docs/decisions.md`,
`CLAUDE.md`.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 1 | 0 | 0 | 0 |
| mineur | 3 | 0 | 0 | 0 |

Quatre tests unitaires ajoutés en revue (ajout pur, consignés dans
`docs/tests/rapportHebdo.md`) ; aucun scénario ni test existant modifié.
Point tranché, hors constat : le départage par identifiant de session le
plus petit, à égalité d'ancienneté, n'est pas écrit dans RG-0013 ;
l'utilisateur l'a confirmé le 2026-12-10, et le cadrage le note.

## Constats

### rapportHebdo-TECH-16 — Le choix de l'origine par lien n'est vérifié par aucun test

- **Gravité :** majeur
- **Catégorie :** test-faible
- **Localisation :** `EntreesReprises.java` (`origine`) ; `EntreesReprisesTest`
- **Constat :** dans tous les tests, la session d'origine a aussi
  l'identifiant le plus petit et une entrée la plus ancienne égale ou
  antérieure : le départage par ancienneté puis identifiant donne le même
  résultat que le lien. On peut supprimer le filtre par lien, ou ignorer le
  repli quand les liens sont circulaires, sans qu'aucun test échoue. Le cœur
  de la règle (« la session d'origine, dont les autres sont issues ») n'était
  donc vérifié que par hasard.
- **Preuve :** PIT, 5 mutants survivants : lignes 57 (les deux lambdas du
  filtre rendues `true` ou `false`) et 62 (condition `origines.isEmpty()`
  inversée : avec des liens circulaires, l'entrée restait dans les deux
  sessions).
- **Décision :** corrigé (commit 140a15f) : tests « le lien l'emporte sur
  l'ancienneté et sur l'identifiant de session » (origine `Z`, session issue
  `A`) et « avec des liens circulaires, l'entrée ne reste que dans une
  session », verts d'emblée ; PIT 100 % ensuite.
- **Décision importante requise :** non

### rapportHebdo-TECH-17 — Origine recalculée pour chaque entrée : coût quadratique

- **Gravité :** mineur
- **Catégorie :** autre (performance ; pas de catégorie dédiée)
- **Localisation :** `EntreesReprises.java` (`garde`, `origine`, `entreeLaPlusAncienne`)
- **Constat :** `garde` appelait `origine` pour chaque entrée de chaque
  session, et le comparateur recalculait l'entrée la plus ancienne de chaque
  candidate (en parcourant toutes ses entrées) à chaque comparaison. Quand
  aucune session n'est issue d'une autre (par exemple deux sessions issues
  d'une même session purgée), le coût est quadratique dans le nombre
  d'entrées partagées.
- **Preuve :** mesure hors build (`jshell`, deux sessions partageant N
  prompts) : sans lien, 68 ms pour 1 000, 144 ms pour 2 000, 433 ms pour
  4 000 ; extrapolé à 35 000 entrées, de l'ordre de 30 s. Avec lien : 4 ms.
  Pas de test rouge (un test de durée serait instable).
- **Décision :** corrigé (commit 7713b04, `refactor:`, comportement
  inchangé, tests verts) : origine calculée une fois par identifiant et
  entrée la plus ancienne une fois par session. Après : 7 ms pour 4 000
  sans lien.
- **Décision importante requise :** non

### rapportHebdo-TECH-18 — Identifiant vide pris pour un identifiant

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `JsonlSourceSessions.java` (`idEntree`, identifiant d'un appel)
- **Constat :** un `uuid` ou un `requestId` présent mais vide (`""`) est
  gardé comme identifiant. Toutes les entrées à identifiant vide de sessions
  différentes seraient alors prises pour une même entrée reprise et ne
  resteraient que dans une session. Le cadrage dit qu'une entrée sans
  identifiant n'est jamais reprise, sans dire si un identifiant vide en est
  un. Ce cas n'a pas été observé dans les sessions réelles.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commit 1308445), option choisie par l'utilisateur
  le 2026-12-10 : un identifiant vide est traité comme absent. Preuves rouges :
  `JsonlSourceSessionsTest.prompt_a_uuid_vide` et `appel_a_request_id_vide`
  (un appel au `requestId` vide est identifié par l'`uuid` de son premier
  morceau). La clé de regroupement des morceaux d'un appel (RG-0005) n'est
  pas changée.
- **Décision importante requise :** oui, mineure (précise le cadrage ; tranchée)

### rapportHebdo-TECH-19 — Session reconstruite champ par champ dans `EntreesReprises`

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `EntreesReprises.java` (`sansEntreesDesAutres`), `Session.java`
- **Constat :** `sansEntreesDesAutres` recopie les neuf champs de `Session`
  pour n'en changer que deux. `Session` garde un constructeur sans `issueDe`
  pour les appels existants : si un champ est ajouté de la même façon,
  cette recopie compilera encore en appelant l'ancien constructeur et
  perdra le nouveau champ sans le signaler.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commit 37c7666, `refactor:`), option choisie par
  l'utilisateur le 2026-12-10 : `Session.avecEntrees(prompts, appels)`,
  seul endroit qui recopie les autres champs ; comportement inchangé, tests
  verts.
- **Décision importante requise :** non (choix de conception mineur)

## Points de la checklist vérifiés sans constat

- **`derived-from` mal formée** : `sessions` absent, chaîne ou nombre → rien ;
  objet → ses valeurs sont parcourues, et seules celles qui sont des objets
  avec un `id` textuel compteraient (format non observé, sans effet néfaste) ;
  `id` absent ou non textuel → ignoré ; la session elle-même (`compact`) →
  ignorée.
- **Liens circulaires** : repli sur l'ancienneté puis l'identifiant ; testé
  depuis TECH-16.
- **Même identifiant deux fois dans une session** : la session figure deux
  fois parmi les candidates ; le résultat reste juste (elle n'est pas issue
  d'elle-même).
- **Espace de noms commun aux `uuid` et aux `requestId`** : formats distincts
  (`req_…` et UUID) ; une collision supposerait un `requestId` égal à l'`uuid`
  d'une autre entrée. Pas de constat.
- **Appel sans `requestId`** : chaque morceau sans `requestId` est un appel à
  lui seul (RG-0005), son « premier morceau » est donc lui-même ; la copie
  garde son `uuid`. Conforme au cadrage.
- **Deux fichiers de même identifiant de session** : les deux gardent
  l'entrée (comparaison par identifiant). Cas non observé, sans constat.
- **Hexagone** : la règle est dans le domaine, pure ; l'application l'appelle
  avant le rattachement ; l'adaptateur ne fait que traduire le format
  (`compact` désignant la session elle-même compris). ArchUnit vert.
- **Tests existants** : `quatre_totaux_d_un_appel` a été adapté (l'appel
  porte un identifiant), avec l'accord de l'utilisateur consigné dans le
  commit f881ab3.
- **Décisions et hors périmètre** : aucune bibliothèque ni aucun port ajouté,
  aucune décision nouvelle ; le coût (RG-0006) n'est pas touché, comme prévu.

---

# Revue technique de RG-0010 (noms réservés en `_`, CA-06)

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ c5e4154 (`git diff master...feat/recadrages`, de c1a2c24 à c5e4154)
**Outils :** build ✓ · tests ✓ (241) · scénarios 38/38 · ArchUnit ✓ · `LivraisonIT` ✓ · PIT 100 % (102/102, lignes 213/213)

Livrables relus : le diff, `docs/tech/rapportHebdo.md` (nommage des
sous-dossiers), `docs/features/rapportHebdo.md` (RG-0010),
`docs/tests/rapportHebdo.md` (section RG-0010), `docs/decisions.md`,
`CLAUDE.md`.

PIT ne porte que sur `domaine` et `application` (D-0014) : le code touché
(`FichiersDepotRapports.pris`, dans `persistance`) n'y est pas soumis. Il a
été muté à la main, hors build, avec `FichiersDepotRapportsTest` : `pris`
réduit au registre seul (4 échecs), au préfixe `_` seul (8), `||` changé en
`&&` (12), `true` (12), `false` (12). Aucun mutant survivant ; fichier
restauré.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 0 | 0 | 0 | 0 |
| mineur | 0 | 1 | 0 | 0 |

Aucun test ni scénario ajouté ou modifié en revue.

## Constats

### rapportHebdo-TECH-20 — Projet au chemin relatif : nom réservé attribué

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `FichiersDepotRapports.java` (`nom`, boucle des suffixes) ;
  `JsonlSourceSessions.java` (`cwd` pris tel quel)
- **Constat :** un projet dont le chemin n'a pas de parent et n'est pas une
  racine de lecteur, c'est-à-dire un chemin relatif d'un seul élément
  (`_outils`), sort de la boucle des préfixes sans avoir été préfixé ; la
  boucle des suffixes ne consulte que le registre (`containsValue`), pas la
  réservation : il reçoit `_outils`, nom réservé à dev-journal. Atteignable
  seulement par un `cwd` relatif dans un fichier de session (la commande
  `rapport` rend le chemin absolu) ; jamais observé, Claude Code enregistre
  un `cwd` absolu. Utiliser `pris` dans la boucle des suffixes ne suffit pas :
  `_outils-2`, `_outils-3`… commencent tous par `_`, la boucle ne finirait
  pas.
- **Preuve :** non démontré par un test du build ; constaté hors build
  (`jshell` sur `target/classes`) : `ecrire(new Projet(Path.of("_outils")), …)`
  rend `<dossier central>/_outils/2026-12-06.md`.
- **Décision :** accepté (choix de l'utilisateur le 2026-12-10 : cas non
  observé, Claude Code enregistre un `cwd` absolu). Options écartées :
  (b) traiter un `cwd` relatif comme illisible à la lecture des sessions
  (RG-0009) ; (c) donner à un nom réservé sans parent un préfixe de repli
  (RG-0010 repassant en `brouillon`).
- **Décision importante requise :** oui, tranchée (option a)

## Points de la checklist vérifiés sans constat

- **Racines** : `D:\_outils` → `d-_outils` (lettre du lecteur, testé) ; une
  racine UNC (`\\serveur\partage\`) donne un nom sans `_` (caractères non
  alphanumériques retirés) : un nom préfixé ne commence jamais par `_`, seul
  le nom du répertoire du projet le peut.
- **Nom en `_` déjà au registre** : rendu tel quel avant tout contrôle,
  conforme à la décision de l'utilisateur consignée au cadrage ; testé. Le
  test écrit `projets.properties` directement : c'est le seul moyen d'obtenir
  un registre antérieur à la réservation ; il vérifie le comportement (le
  nom gardé), pas l'implémentation.
- **Registre illisible, dossier central inaccessible, écriture interrompue** :
  inchangés par ce diff (TECH-07 et suivants).
- **Hexagone** : la réservation est dans `FichiersDepotRapports`, avec le reste
  du nommage (RG-0010), comme le prévoit la matrice du cadrage. ArchUnit vert.
- **Tests** : les cinq tests et le scénario CA-06 vérifient l'emplacement
  produit (comportement) ; l'étape `Alors` du scénario vérifie l'existence du
  fichier. Aucun test ni scénario existant modifié.
- **Décisions et hors périmètre** : aucune bibliothèque, aucun port, aucune
  décision nouvelle ; rien de recadrages n'est implémenté ici (seule la
  réservation, demandée par recadrages-RG-0011).
- **Lisibilité** : `pris` nomme la règle et cite son origine. Le cadrage dit
  « traité comme pris à chaque étape (nom du répertoire, puis chaque nom
  préfixé) » : exact, l'étape des suffixes n'étant pas concernée hors
  TECH-20.
