# Décisions transverses

Conventions : `docs/workflow.md` (étape 2). Une décision `retenue` s'applique à
tout le projet ; la changer = nouvelle décision qui `remplace` l'ancienne.

Contraintes de départ (données par l'utilisateur) : Java 25, Maven,
architecture hexagonale, pas de Spring, aucun appel API (tout déterministe),
Windows comme plateforme principale.

---

## D-0001 — Un seul module Maven, frontières vérifiées par ArchUnit

**Statut :** retenue

Contexte : l'hexagone doit être respecté (le domaine ne dépend de rien).
Options : multi-module Maven (domaine / application / adaptateurs), le
compilateur garantit les dépendances ; ou un module unique avec packages
`domaine`, `application`, `adaptateur`, et des tests ArchUnit qui échouent si
une dépendance va dans le mauvais sens.
Choix proposé : **module unique + ArchUnit**. Même garantie en pratique, sans
la lourdeur du multi-module pour un projet de cette taille. Passage en
multi-module possible plus tard sans toucher au code.

## D-0002 — Lecture JSON : Jackson en modèle arbre

**Statut :** retenue

Contexte : le JDK n'a pas de parseur JSON ; le format des sessions n'est pas
documenté et change (rapportHebdo-RG-0009).
Options : Jackson (mapping vers des classes, ou modèle arbre `JsonNode`),
Gson, parseur maison.
Choix proposé : **Jackson `jackson-databind`, modèle arbre uniquement**. On
lit seulement les champs utiles ; un champ ou type inconnu est ignoré par
construction, sans classe qui casse au premier changement de format. Parseur
maison écarté (coût et bugs pour rien).

## D-0003 — Historique git : appel de la commande `git`

**Statut :** retenue

Options : JGit (bibliothèque Java), ou lancer `git log` en sous-processus.
Choix proposé : **commande `git`** (`git log --all` avec un format à
séparateurs). Aucune dépendance, et c'est ce qu'utilise IntelliJ, la référence
de rapportHebdo-RG-0008. Un commit de merge = un commit à plusieurs parents.
Écarté : JGit, lourd et pas toujours identique au vrai git.

## D-0004 — Ligne de commande : picocli

**Statut :** retenue

Options : picocli, ou analyse des arguments à la main.
Choix proposé : **picocli** (un seul jar, sans dépendance transitive) : aide,
validation et sous-commandes gratuites. À la main reste acceptable vu le peu
de commandes : à trancher selon ta tolérance aux dépendances.

## D-0005 — Configuration : fichier `.properties` dans le dossier central

**Statut :** retenue

Dossier central par défaut : `~/.dev-journal/`. Configuration dans
`~/.dev-journal/config.properties`, lue avec `java.util.Properties` (aucune
dépendance). Rapports dans `~/.dev-journal/rapports/<projet>/`. Valeurs par
défaut codées, le fichier ne sert qu'à surcharger.

## D-0006 — Planification : Planificateur de tâches Windows, application idempotente

**Statut :** retenue

Une tâche planifiée avec deux déclencheurs : chaque dimanche à 11:01, et à
l'ouverture de session ; option « exécuter dès que possible si une exécution a
été manquée ». C'est l'application qui fait le rattrapage et ne reproduit
jamais un rapport existant (rapportHebdo-RG-0012) : la lancer en trop ne coûte
rien, donc le déclencheur peut rester simple. La commande d'installation de la
tâche est fournie à l'utilisateur, qui l'exécute lui-même (réglage système).

## D-0007 — Livraison : jar exécutable + script de lancement

**Statut :** retenue

Un jar unique contenant les dépendances (plugin Maven Shade) et un script
`dev-journal.cmd`. Image native ou jpackage écartés pour la v0.

## D-0008 — Build : Maven Wrapper

**Statut :** retenue

Maven n'est pas installé sur la machine. Le Maven Wrapper (`mvnw`) fixe la
version de Maven dans le projet et la télécharge au premier lancement
(téléchargement à confirmer par l'utilisateur au moment de la mise en place).

## D-0009 — Tests : JUnit 5, AssertJ, ArchUnit, horloge injectée

**Statut :** retenue

JUnit 5 + AssertJ pour les tests unitaires (TDD). ArchUnit pour l'hexagone
(D-0001). Le temps passe toujours par un `java.time.Clock` injecté : aucun
`now()` en dur, sinon les semaines ne sont pas testables. Les jeux de test
JSONL sont **synthétiques**, jamais copiés de vraies sessions (elles
contiennent des données personnelles). Les tests bout à bout seront traités à
part (étape « tests bout à bout »).

## D-0010 — Tests bout à bout : Cucumber-JVM, Gherkin français

**Statut :** retenue

Contexte : les scénarios doivent être lisibles par quelqu'un qui ne connaît
pas le code, et les CA sont déjà rédigés en « Étant donné / Quand / Alors ».
Options : Cucumber-JVM ; Serenity BDD (rapports riches, mais lourd) ; Robot
Framework (Python, hors stack) ; JUnit avec noms d'affichage (illisible hors
développeurs).
Choix : **Cucumber-JVM avec `# language: fr`**, rapport HTML intégré. Le
format des CA se traduit presque directement.

## D-0011 — Frontière des tests bout à bout : CLI réelle, horloge et chemins injectés

**Statut :** retenue

Les scénarios entrent par le vrai point d'entrée de la CLI et utilisent les
vrais adaptateurs sur des dossiers temporaires. Seuls l'horloge et les chemins
(sessions, dossier central) sont injectables, ce qui impose que le point
d'entrée accepte ces paramètres. Un ou deux tests lancent en plus le jar
livré dans un processus séparé pour vérifier qu'il démarre. Écarté : tests
uniquement en processus séparé (impossible de fixer l'heure proprement).

## D-0012 — Convention de commit : type, résumé, référence aux RG

**Statut :** retenue

Format : `<type>: <résumé à l'impératif, en français>`.
Types : `feat` (comportement), `test` (tests seuls), `refactor` (sans
changement de comportement), `fix`, `docs`, `build`, `chore`.
Pied de message `Refs: <id RG>[, <id RG>]` obligatoire dès qu'une RG est
concernée.
Granularité : **un commit à chaque vert** (test + code ensemble) ; chaque
refactor dans son propre commit ; jamais de commit avec un test unitaire ou
ArchUnit rouge.
Raison : dev-journal pourra rattacher chaque commit à une RG et à une étape,
et mesurer le rythme du TDD et la part de refactor. Écarté : un commit par
RG, plus lisible mais qui efface le cycle.

## D-0013 — Une branche par fonctionnalité

**Statut :** retenue

L'implémentation d'une fonctionnalité se fait sur `feat/<nomFonctionnalite>`,
partie de `main`. Le cadrage (étapes 1 à 4) reste sur `main`. La branche est
mergée dans `main` après la revue fonctionnelle, par un commit de merge
(`--no-ff`) pour que la livraison reste visible dans l'historique. Écarté :
travailler sur `main`, plus simple mais sans diff clair à relire.
Complétée par D-0021 : ce merge passe par une pull request.
Remplacée en partie par D-0027 : le cadrage se fait aussi sur la branche de
la fonctionnalité, plus sur `main`.

## D-0014 — Mutation testing avec PIT

**Statut :** retenue

Contexte : un TDD discipliné peut produire des tests faibles ; la couverture
de code ne le détecte pas (elle encourage même les tests creux).
Choix : **PIT** (plugin Maven) sur les packages `domaine` et `application`,
lancé à la revue technique. Un mutant survivant est un constat `test-faible`.
Pas de seuil bloquant au départ : on observe le score sur les premières
fonctionnalités avant d'en fixer un. Écartés : seuil de couverture JaCoCo,
analyseurs statiques lourds (bruyants pour cette taille de projet).

## D-0015 — Avertissements du compilateur traités comme des erreurs

**Statut :** retenue

`-Xlint:all -Werror` à la compilation : un avertissement casse le build.
Coût nul, empêche l'accumulation silencieuse.

## D-0016 — Emplacement du dossier central modifiable par variable d'environnement

**Statut :** retenue

Contexte : rapportHebdo-RG-0010 veut un dossier central « modifiable par
paramètre ». Il ne peut pas l'être par `config.properties`, qui se trouve
lui-même dans ce dossier (D-0005).
Choix : variable d'environnement `DEV_JOURNAL_DOSSIER` ; absente ou vide, le
défaut `~/.dev-journal/` s'applique. Elle déplace tout le dossier central :
`config.properties` et `rapports/` suivent. Réglée une fois, elle vaut pour
la tâche planifiée comme pour les lancements à la main.
Écarté : option de ligne de commande `--dossier-central`, qu'il faudrait
répéter à chaque lancement ; un oubli éparpillerait les rapports et le
registre des noms de projets entre deux dossiers.

## D-0017 — Commande `planification` : script PowerShell affiché, lanceur à côté du jar

**Statut :** retenue

Contexte : D-0006 veut une tâche à deux déclencheurs (hebdomadaire et à
l'ouverture de session) avec rattrapage des exécutions manquées ;
`schtasks /create` ne sait poser qu'un déclencheur par commande.
Choix :
- `dev-journal planification` affiche, sans rien exécuter, une commande
  PowerShell `Register-ScheduledTask` : tâche `dev-journal`, déclencheur
  hebdomadaire au jour du reset et une minute après son heure (réglage de
  rapportHebdo-RG-0001, passage au jour suivant si l'heure dépasse 23:59),
  déclencheur à l'ouverture de session, option `StartWhenAvailable`, action
  `<lanceur> programme`.
- Le lanceur est `dev-journal.cmd`, dans le dossier du jar en cours
  d'exécution ; le point d'entrée le reçoit par `Environnement`, comme les
  autres chemins (D-0011), pour être testable.
- Le jar Shade et `dev-journal.cmd` (D-0007) sont construits dans
  rapportHebdo-RG-0012, puisque la commande affichée y renvoie.
Écarté : deux commandes `schtasks` (deux tâches à tenir à jour), et un
fichier XML de tâche à importer (moins lisible pour l'utilisateur, qui doit
relire ce qu'il exécute).

## D-0018 — Journal des échecs du lancement programmé : nouveau port `JournalEchecs`

**Statut :** retenue

Contexte : rapportHebdo-RG-0012 (complétée après rapportHebdo-TECH-15) veut
qu'un échec de production n'arrête pas le lancement programmé, et qu'il soit
affiché et ajouté à `<dossier central>/journal.txt`.
Choix :
- `LancementProgramme` entoure chaque production d'un `try`/`catch
  (RuntimeException)` : les adaptateurs signalent déjà leurs erreurs par des
  exceptions non vérifiées (`UncheckedIOException`). Il rend un résultat
  `Lancement(List<RapportProduit> produits, List<EchecProduction> echecs)` ;
  `EchecProduction(Projet, LocalDate dateFin, String cause)`, la cause étant le
  message de l'exception.
- Nouveau port de sortie `application/port/JournalEchecs`
  (`consigner(Instant, EchecProduction)`), appelé par `LancementProgramme` à
  chaque échec ; adaptateur `adaptateur/sortie/fichier/FichierJournalEchecs`
  qui ajoute la ligne (création si absent, `APPEND`).
- `programme` affiche les rapports produits comme avant, puis chaque échec
  (« Échec du rapport de <projet>, semaine se terminant le <date> : <cause> »).
  Le code de sortie reste 0 : le lancement a fait ce qu'il pouvait, et le
  journal porte les échecs.
Écarté : un code de sortie 1 en cas d'échec (visible dans l'historique du
Planificateur de tâches) : l'étape existante « le lancement programmé
s'exécute », dont dépend le scénario validé RG-0012-CA-04, exige le code 0 ;
écrire le journal depuis la commande `programme` (adaptateur
d'entrée) : la règle « consigner chaque échec » resterait hors de
l'application et ne serait pas testée par `LancementProgramme` ; ajouter une
méthode à `DepotRapports` : le journal n'est pas un rapport.

## D-0019 — Le package `adaptateur` est remplacé par `presentation`, `persistance` et `source`

**Statut :** retenue

Remplace, dans D-0001, le package `adaptateur` ; le module unique et ArchUnit
restent.
Contexte : à la relecture de rapportHebdo, l'utilisateur trouve que
`adaptateur` est un fourre-tout. Il veut voir à part les entrées de
l'application et ce qu'elle écrit.
Choix :
- `presentation` : les entrées. `presentation.cli` : `DevJournal`,
  `CommandeRapport`, `CommandeProgramme`, `CommandePlanification`,
  `Environnement`, et `Assemblage`, la racine de composition que les commandes
  créent.
- `persistance` : ce que l'application écrit, et la mise en forme de ce
  qu'elle écrit. `persistance.fichiers` : `FichiersDepotRapports`,
  `FichierJournalEchecs` ; `persistance.markdown` : `MarkdownMiseEnForme`.
- `source` : ce que l'application lit sans le posséder.
  `source.sessions` : `JsonlSourceSessions` ; `source.git` :
  `GitCliHistorique` ; `source.config` : `ConfigurationProperties`.
- ArchUnit (`HexagoneTest`) : l'application ne dépend ni de `presentation`, ni
  de `persistance`, ni de `source` ; `persistance` et `source` ne dépendent pas
  de `presentation`, ni l'un de l'autre.
- Mise en œuvre : déplacement seul, sans changement de comportement ; les tests
  suivent leurs classes ; un commit `refactor:` par package, build complet vert
  à chaque commit ; sur `feat/rapportHebdo`, avant son merge dans `master`.
Écarté : deux packages seulement (`presentation`, `persistance`) : la lecture
des sessions, de git et de la configuration y serait rangée à tort dans
`persistance`, qui redeviendrait un fourre-tout ; `MarkdownMiseEnForme` dans
`presentation`, réservé aux entrées ; `Assemblage` dans un package à part,
inutile tant qu'il n'est créé que par les commandes.

## D-0020 — Intégration continue : GitHub Actions lance `verify` sous Windows

**Statut :** retenue

Contexte : avant de merger `feat/rapportHebdo` dans `master`, l'utilisateur
veut qu'un build complet, sans rien sauter, tourne automatiquement sur GitHub
(`tatasss/dev-journal`), qui n'avait aucune intégration continue.
Choix :
- Un workflow GitHub Actions, `.github/workflows/build.yml`, déclenché à
  chaque `push` sur toute branche et à chaque pull request.
- Machine `windows-latest` : Windows est la plateforme principale, et les
  tests en dépendent (chemins `D:\…`, verrous de fichiers Windows, lanceur
  `.cmd` vérifié par `LivraisonIT`).
- JDK 25 Temurin par `actions/setup-java`, avec le cache Maven ; build par le
  wrapper (D-0008) : `.\mvnw.cmd --batch-mode verify`. C'est le build complet
  de `CLAUDE.md` : compilation `-Werror`, tests unitaires, ArchUnit, jar, les
  32 scénarios et `LivraisonIT`. Rien n'est sauté.
- PIT n'y est pas : il reste un outil de la revue technique (D-0014), lancé à
  la main.
- Durée maximale : 20 minutes ; le rapport Cucumber
  (`target/cucumber/rapport.html`) est gardé comme artefact du build, même en
  cas d'échec.
Écarté : une machine Linux, moins chère et plus rapide, mais les tests
écrits pour Windows y échoueraient ; `mvn package`, qui s'arrête avant les
scénarios et `LivraisonIT` (phase `verify`).

## D-0021 — Tout merge dans `master` passe par une pull request

**Statut :** retenue (par l'utilisateur, le 2026-12-13)

Contexte : D-0013 dit seulement que la branche est mergée par un commit de
merge (`--no-ff`). Le merge de `feat/recadrages` (RG-0013, `d46cf9d`) a été
fait en local, puis poussé sur `master` sans relecture sur GitHub.
L'utilisateur a demandé le 2026-12-10 que la règle soit explicite.
Choix : aucun merge dans `master` ne se fait en local. La branche est poussée,
une pull request est ouverte vers `master` sur GitHub (`tatasss/dev-journal`),
l'intégration continue (D-0020) doit y être verte, et le merge se fait par
la pull request, en commit de merge (D-0013). Claude ouvre la pull request ;
il ne la merge pas et n'active pas le merge automatique sans demande
explicite de l'utilisateur.
Écarté : le merge local `--no-ff` puis `push`, qui contourne la relecture et
le build de la pull request.

## D-0022 — recadrages : sous-packages, trois nouveaux ports, code partagé avec rapportHebdo

**Statut :** retenue

Contexte : recadrages (cadrage technique `docs/tech/recadrages.md`) ajoute une
quinzaine de classes, lit les sessions autrement que rapportHebdo (suite
d'échanges, et non chiffres par session) et écrit un autre fichier.
Choix :
- Sous-packages `domaine.recadrages` et `application.recadrages` (et
  `application.recadrages.port`) ; les adaptateurs restent rangés par
  technique (`source.sessions`, `persistance.fichiers`,
  `persistance.markdown`). ArchUnit applique aux sous-packages les règles de
  leur parent.
- Trois nouveaux ports : `SourceJournaux` (sessions en journaux d'échanges),
  `DepotReleves`, `MiseEnFormeReleve`. `HistoriqueGit` est réutilisé.
- Code partagé, modifié par refactor sans changement de comportement, les
  tests de rapportHebdo restant inchangés et verts : `EntreesReprises` donne
  l'origine de tout identifiant d'entrée ; `Commit` gagne le hash complet et
  le message complet ; une classe `LectureJsonl` porte ce que
  `JsonlSourceSessions` et `JsonlSourceJournaux` reconnaissent en commun
  (prompt humain, `cwd`, titres, `derived-from`, lignes ignorées) ;
  `ConfigurationProperties` lit les réglages de recadrages.
Écarté : enrichir `Session` des textes et des outils (rapportHebdo
porterait en mémoire ce dont il ne se sert pas, et chaque changement de
recadrages toucherait son modèle) ; dupliquer la lecture JSONL et la règle
des entrées reprises (deux reconnaissances du prompt humain finiraient par
diverger) ; tout mettre à plat dans `domaine` et `application`, où les
classes des deux fonctionnalités se mêleraient.

## D-0023 — Scénarios d'une fonctionnalité en cours : écartés du build RG par RG

**Statut :** retenue

Contexte : depuis que les scénarios sont dans `verify` (rapportHebdo, 28/28
verts), un scénario rouge casse le build et l'intégration continue (D-0020).
Or l'étape 3 écrit les scénarios **avant** l'implémentation : les 42 de
recadrages sont rouges (étapes non définies) jusqu'à l'étape 5. Vérifié le
2026-12-10 : un seul scénario de recadrages fait échouer `verify`
(`UndefinedStepException`).
Choix :
- Un filtre d'étiquettes écarte les RG dont les scénarios ne sont pas encore
  censés passer : `not (@recadrages-RG-0001 or …)`. Il est dans
  `src/test/resources/junit-platform.properties` (clé
  `cucumber.filter.tags`), jamais dans le `.feature`, qui reste gelé une fois
  validé. Corrigé le 2026-12-10 avec l'accord de l'utilisateur, avant toute
  application : d'abord prévu dans `ScenariosIT` (`@ConfigurationParameter`),
  le filtre y passait avant l'option `-Dcucumber.filter.tags` et empêchait de
  lancer un seul scénario ; une propriété système passe avant le fichier.
- À l'étape 5, quand l'implémentation d'une RG est terminée, son étiquette
  est retirée du filtre, dans le commit qui rend ses scénarios verts : la
  RG entre alors dans le build et n'en ressort plus.
- Les scénarios écartés restent lançables à la main
  (`-Dcucumber.filter.tags=@recadrages-RG-0001`), ce qui garde la boucle
  extérieure du TDD visible.
- Une fonctionnalité dont toutes les RG sont dans le build n'a plus rien
  dans le filtre.
Écarté : laisser `verify` rouge sur la branche (l'intégration continue ne
dirait plus rien pendant toute l'implémentation) ; une étiquette `@en-cours`
dans le `.feature` (la retirer modifierait un fichier validé, ce que le hook
`proteger-features.js` interdit sans accord) ; sortir tous les scénarios du
build jusqu'à la fin de la fonctionnalité (une régression d'une RG déjà
verte passerait inaperçue).

## D-0024 — Scénarios : état partagé entre les classes d'étapes de deux fonctionnalités

**Statut :** retenue (par l'utilisateur, le 2026-12-10, avec le complément de recadrages-TECH-11)

Contexte : les scénarios de recadrages réutilisent des étapes de rapportHebdo
(« une session "S1" lancée depuis… », « nous sommes le… », « la durée de
conservation est de… », « le fichier … existe dans le dossier central ») et
en ajoutent de nouvelles (prompt avec texte, réponse de Claude, lancement du
relevé, assertions sur le relevé). Les nouvelles étapes doivent écrire dans
les mêmes sessions et lire le même écran que les anciennes. Or Cucumber crée
une instance par classe d'étapes et par scénario, sans partage, et interdit
d'hériter d'une classe qui définit des étapes. Toutes les étapes sont
aujourd'hui dans `EtapesRapportHebdo`, avec leur état.
Choix proposé :
- Ajouter `io.cucumber:cucumber-picocontainer` (module officiel
  d'injection de Cucumber, version donnée par le `cucumber-bom` déjà
  importé ; portée `test`).
- Sortir de `EtapesRapportHebdo`, par un refactor sans changement de
  comportement, l'état et les aides communes (racine temporaire, zone,
  horloge, sessions, écran, `lancer`, `transposer`, `ajouter`…) dans une
  classe `Monde`, injectée dans `EtapesRapportHebdo` et dans une nouvelle
  `EtapesRecadrages`. Les 28 scénarios de rapportHebdo restent verts : c'est
  la preuve que le refactor ne change rien.
- Complément (recadrages-TECH-11, option b choisie par l'utilisateur le
  2026-12-10) : une classe d'étapes peut aussi recevoir par injection la
  classe d'étapes d'une autre fonctionnalité et appeler ses méthodes d'étapes,
  pour réutiliser une préparation qui y est écrite (`EtapesRecadrages` reçoit
  `EtapesRapportHebdo` pour `une_session_lancee_depuis`, `recoit_le_titre`,
  `une_session_issue_de`). Conséquence acceptée : renommer ou changer ces
  méthodes casse les scénarios de l'autre fonctionnalité ; le build le
  signale.
Écarté : écrire les étapes de recadrages dans `EtapesRapportHebdo` (fichier
de l'autre fonctionnalité, qui grossirait de quelques centaines de lignes ;
règle 13) ; un état `static` partagé (fuites entre scénarios, nettoyage à la
main) ; déplacer ces trois préparations dans `Monde` (modifie
`EtapesRapportHebdo`, fichier de rapportHebdo).

## D-0025 — Reverts : hash et message complets sans changer `Commit`

**Statut :** retenue (par l'utilisateur, le 2026-12-10)

Contexte : D-0022 prévoit que `Commit` gagne le hash complet et le message
complet (RG-0008 de recadrages), les tests de rapportHebdo restant inchangés
et verts. Mais `GitCliHistoriqueTest.champs_d_un_commit` (rapportHebdo-RG-0008)
compare un `Commit` entier par égalité de record : deux composants de plus le
rendent rouge, sauf à modifier ce test (interdit) ou à redéfinir `equals` de
`Commit` pour ignorer deux de ses composants (surprenant pour un record).
Choix proposé :
- `Commit` reste tel quel. Le port `HistoriqueGit` gagne une méthode
  `commitsDetailles(Path depot)` qui rend des `CommitDetaille(Commit commit,
  String hash, String message)` (record du domaine, à côté de `Commit`),
  lus par le même `git log --all` avec `%H` en plus.
- `commits(depot)` garde son comportement : rapportHebdo ne change pas, ses
  tests restent inchangés et verts.
Écarté : ajouter les deux champs à `Commit` avec un `equals` réduit ;
adapter le test de rapportHebdo ; un second port propre à recadrages (même
commande git, même adaptateur, deux interfaces pour une seule source).

## D-0026 — Complexité du code mesurée par PMD dans le build

**Statut :** retenue (par l'utilisateur, le 2026-12-10)

Contexte : recadrages-FONC-07. Le code hors domaine avait des méthodes d'une
centaine de lignes et des `if` imbriqués dans deux boucles, sans que le build
le signale. Une mesure ponctuelle avec PMD 7 en a trouvé 30 ; corrigés par
refactor, ils peuvent revenir.
Choix proposé :
- `maven-pmd-plugin` (3.28.0, compatible Java 25) branché sur `verify`
  (`pmd:check`, échec du build au premier constat), sur `src/main/java`.
- Règles limitées à la complexité, dans un fichier `pmd-regles.xml` à la
  racine : `CognitiveComplexity` (seuil 10 par méthode),
  `CyclomaticComplexity` (8 par méthode), `NcssCount` (20 par méthode),
  `AvoidDeeplyNestedIfStmts` (2), `NPathComplexity` (50).
- Pas d'exclusion par annotation : un dépassement se corrige ou se discute.
Écarté : SonarQube (serveur à faire tourner, hors de portée d'un CLI
local) ; Checkstyle (style plus que complexité) ; le jeu de règles complet
de PMD (bruit, conventions contraires au projet).

## D-0027 — Le cadrage se fait aussi sur la branche de la fonctionnalité

**Statut :** retenue

Contexte : D-0013 dit que le cadrage (étapes 1 à 4) reste sur `main`. Depuis
D-0021, rien n'entre dans `master` sans pull request, et le cadrage de
conformite se fait sur `feat/conformite`. Le 2026-12-13, en tranchant
conformite Q5, l'utilisateur a décidé que tout commit sur `master` hors merge
est un écart (conformite-RG-0009), cadrage compris.
Choix proposé : toutes les étapes d'une fonctionnalité, cadrage compris, se
font sur `feat/<nomFonctionnalite>` ; aucun commit direct sur `master`. Remplace
la phrase de D-0013 sur le cadrage ; le reste de D-0013 est inchangé.
Écarté : garder le cadrage sur `main`, contraire à D-0021 et à la pratique.

## D-0028 — conformite : sous-packages, lecture des sessions à côté de celle de recadrages, deux nouveaux ports

**Statut :** retenue

Contexte : conformite (`docs/tech/conformite.md`) a besoin de presque tout ce
que recadrages lit d'une session (appels d'outils, résultats, refus,
positions, entrées reprises), plus quelques champs que recadrages ignore
(`gitBranch`, `toolUseResult.hiddenRunFailure`, `bashEditDiff`,
`backgroundTaskId`, statut des notifications de tâche) ; et des commits avec
leur date de commit et leurs fichiers. La fiche met hors périmètre toute
modification de rapportHebdo, de recadrages et de leurs fichiers, sauf
rapportHebdo-RG-0002.
Choix proposé :
- sous-packages `conformite` dans `domaine`, `application` (et `port`),
  comme D-0022 ;
- la lecture de recadrages (`LectureJournal`, `JournalSession`, `Echange`,
  `Resultat`) est réutilisée **sans modification** ; une lecture propre à
  conformite (`LectureDetails`), dans le même passage sur chaque fichier
  (`JsonlSourceConformite`), relève les champs manquants par id d'appel ;
- deux nouveaux ports : `SourceConformite` (journaux + détails) et
  `HistoriqueCommits` (commits avec date de commit, message et fichiers ;
  racine de la copie de travail), adaptateur `GitCliCommits` ;
- ajouts sans changement de comportement à trois fichiers d'infrastructure
  partagés : `FichiersDepotReleves` (sous-dossier en paramètre),
  `ConfigurationProperties` (clés `conformite.*`), `Assemblage`/`DevJournal`
  (commande `conformite`) ; leurs tests existants restent inchangés et verts.
Écarté : enrichir `Echange` et `Resultat` de recadrages (change ses records
et ses tests) ; ajouter les commits détaillés à `HistoriqueGit` (port de
rapportHebdo) ; dupliquer le dépôt des relevés et la lecture de la
configuration (~150 lignes en double, deux tolérances qui divergeraient).

## D-0029 — conformite : le calcul du bilan passe dans le domaine

**Statut :** proposée

Contexte : constat conformite-TECH-13. `ProduireBilan` (application)
orchestre les ports, mais applique aussi des règles métier qui n'en
demandent aucun :
- le filtre de portée et de période (RG-0001, RG-0002) ;
- la préparation des commits de session : commandes de commit, « sans dépôt,
  aucun commit de session » (RG-0005, RG-0016) ;
- C3 : un commit n'est lu qu'une fois quand deux projets partagent un dépôt,
  et l'écart reçoit le projet (RG-0008, RG-0012) ;
- le contexte d'un écart : son projet et sa session (RG-0013) ;
- les chiffres du mode d'emploi : lignes ignorées, commits sans lancement
  (RG-0016, RG-0007).

Il connaît aussi chaque contrôle par son nom et sait ce que chacun reçoit.
Ces règles ne sont testées qu'à travers le cas d'usage et ses faux ports.

Choix proposé, sans changement de comportement (aucune RG ni aucun scénario
modifié) :
- **`SessionExaminee`** (domaine) : ce qu'on sait d'une session analysée,
  déjà résolu. Son projet (éventuel), la session citée (identifiant,
  titre), ses actions, ses commits de session, la racine de sa copie de
  travail.
- **`CommitsDeSession.de(actions, commitsDuDepot)`** (domaine) : choisit
  les commandes de commit et applique « sans dépôt, aucun commit de
  session », avant l'appariement existant.
- **`CalculDuBilan`** (domaine, sans port) : reçoit les `SessionExaminee`,
  les commits du dépôt par projet, la portée, la période, les réglages et
  les chiffres de lecture, et rend le `Bilan`. Il porte le catalogue (quel
  contrôle reçoit quoi), le filtre de portée et de période, C3 dédoublonné,
  le contexte des écarts et les chiffres du mode d'emploi.
- **`ProduireBilan`** (application) garde :
  - la lecture des sessions et `SessionsDeLaPeriode` ;
  - la résolution de la portée (rattachement) ;
  - les appels à `HistoriqueCommits`, avec un dépôt lu une fois ;
  - la construction des `SessionExaminee` et l'appel à `CalculDuBilan` ;
  - la mise en forme, l'écriture et la conservation.

  Il ne cite plus aucun contrôle par son nom.
- **Tests** : les tests de `ProduireBilanTest` qui vérifient une règle
  métier passent dans `CalculDuBilanTest` et `CommitsDeSessionTest`.
  `ProduireBilanTest` garde le branchement des ports. La liste
  `docs/tests/conformite.md`, avant et après, est soumise à l'utilisateur
  avant le code (règles 5 et 6 : des tests prévus changent de classe).
- **Commits** : refactor en commits verts successifs, dans cet ordre :
  `CommitsDeSession.de`, `SessionExaminee`, `CalculDuBilan`, puis le
  déplacement des tests. Les 126 scénarios restent verts à chaque étape, et
  PIT est relancé à la fin.

Écarté :
- une interface commune aux contrôles (`occasions(SessionExaminee)`) : aucune
  RG ne demande d'autre contrôle, et C2 (commits sans lancement) comme C3
  (porte sur un dépôt) n'entrent pas dans ce moule. À reprendre si un
  contrôle s'ajoute ;
- garder l'état actuel : les règles restent testées seulement à travers les
  faux ports, et tout nouveau contrôle modifie le cas d'usage.
- la conservation (RG-0014) reste dans le cas d'usage, comme dans
  `ProduireReleve` de recadrages : choix commun au projet, hors de ce
  constat.

Conséquence : `docs/tech/conformite.md` est mis à jour (paquets, ligne de
`ProduireBilan`, couverture des RG). Le cadrage technique repasse en
brouillon pour revalidation.
