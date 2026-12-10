# Workflow de dev

Document vivant. Étapes : 1. cadrage fonctionnel → 2. cadrage technique →
3. scénarios bout à bout → 4. liste des tests unitaires → 5. implémentation
TDD → 6. revue technique → 7. revue fonctionnelle. Les sept étapes sont
définies.

## 1. Cadrage fonctionnel

### Livrables

```
docs/
  CONTEXT.md                  glossaire (manuel) + index des RG (généré)
  features/
    _modele.md                modèle de fiche
    <nomFonctionnalite>.md    une fiche par fonctionnalité
```

- **La fiche fait foi.** CONTEXT.md ne contient aucune règle, seulement l'index.
- L'index est **généré** à partir des fiches, entre les marqueurs
  `<!-- index:debut -->` et `<!-- index:fin -->`. Ne jamais l'éditer à la main.

### Nommage

- `nomFonctionnalite` en camelCase, identique dans le nom de fichier et les
  identifiants (ex. `rapportHebdo.md`).
- RG : `<nomFonctionnalite>-RG-XXXX`, XXXX sur 4 chiffres, incrémenté par
  fonctionnalité (`rapportHebdo-RG-0001`, `-0002`…).
- CA : `<id de la RG>-CA-NN` (`rapportHebdo-RG-0001-CA-01`).
- **Un identifiant n'est jamais réutilisé ni renuméroté.** Une RG retirée passe
  en `abandonnée` ; une RG modifiée en profondeur passe en `remplacée` et pointe
  vers la nouvelle.

### Statuts

Statut de la fiche : `brouillon` | `validée`. Seul le passage à `validée`
(par l'utilisateur, jamais par Claude) ouvre le cadrage technique.

Statut d'une RG, dans cet ordre :

| statut | signification | qui le pose |
|---|---|---|
| `brouillon` | rédigée, en discussion | Claude ou utilisateur |
| `validée` | acceptée par l'utilisateur | utilisateur |
| `implémentée` | code livré, tests unitaires verts | Claude (étape 5) |
| `testée` | tous ses CA couverts par un scénario vert | calculé (étape 3) |
| `vérifiée` | confirmée en revue fonctionnelle | utilisateur (étape 7) |
| `abandonnée` | retirée, gardée pour l'historique | utilisateur |
| `remplacée` | remplacée par une autre RG (lien obligatoire) | utilisateur |

### Syntaxe stricte (lue par le générateur d'index)

- Titre de fiche : `# <nomFonctionnalite> — <libellé>`
- Statut de fiche : ligne `**Statut :** <valeur>` sous le titre.
- RG : titre `### <id RG> — <intitulé court>`, suivi de la ligne
  `**Statut :** <valeur>` (et `**Remplacée par :** <id>` si besoin).
- CA : titre `#### <id CA>`, puis trois lignes `- **Étant donné** …`,
  `- **Quand** …`, `- **Alors** …` (plusieurs `- **Et** …` autorisés).
- Une RG sans au moins un CA est incomplète.

### Règles de conduite pour Claude

- Une **question ouverte** non résolue bloque l'implémentation des RG qu'elle
  cite. Claude ne la tranche pas seul : il la signale et attend.
- Ce qui est en **hors périmètre** n'est pas implémenté, même si c'est simple.
- Une règle découverte en cours d'implémentation est ajoutée à la fiche en
  `brouillon` et signalée, jamais implémentée directement.

## 2. Cadrage technique

Ne démarre que sur une fiche fonctionnelle `validée`.

### Livrables

```
docs/
  decisions.md                décisions transverses au projet (stack, libs, conventions)
  tech/
    <nomFonctionnalite>.md    conception propre à la fonctionnalité
```

- **Décision transverse** (vaut pour tout le projet : bibliothèque, outil,
  convention) → `decisions.md`, identifiant `D-XXXX`, jamais réutilisé.
  Statut : `proposée` | `retenue` | `rejetée` | `remplacée`. Chaque décision
  donne le contexte, les options écartées et la raison du choix.
- **Conception d'une fonctionnalité** → `tech/<nomFonctionnalite>.md`, même nom
  que la fiche. Elle cite les décisions qu'elle applique, sans les recopier.
- Fonctionnalité avec interface : section **Maquettes** obligatoire, validée par
  l'utilisateur avant l'implémentation.

### Contenu obligatoire de `tech/<nomFonctionnalite>.md`

1. Statut (`brouillon` | `validée`) et lien vers la fiche fonctionnelle.
2. Architecture : où la fonctionnalité se place dans l'hexagone (domaine,
   application, ports, adaptateurs).
3. **Matrice de couverture** : chaque RG de la fiche → composant(s) qui la
   portent. Une RG absente de la matrice est un trou.
4. Algorithmes et cas limites non triviaux.
5. Stratégie de test.
6. Questions ouvertes (même règle de blocage qu'à l'étape 1).

### Retour au cadrage fonctionnel

Si le cadrage technique révèle une RG ambiguë, incomplète ou irréalisable :
la question est notée dans le cadrage technique **et** la RG concernée n'est
modifiée qu'avec l'accord de l'utilisateur ; elle repasse alors en `brouillon`
jusqu'à nouvelle validation. Claude ne réinterprète jamais une RG validée en
silence.

## 3. Scénarios bout à bout

Ne démarre que sur une fiche fonctionnelle et un cadrage technique `validés`,
et **avant toute implémentation**. Les scénarios sont la boucle extérieure du
TDD : rouges au départ, chaque cycle de l'étape 5 en rapproche un du vert.

### Livrables

```
src/test/resources/features/<nomFonctionnalite>.feature   scénarios Gherkin en français
src/test/java/.../bout_a_bout/                           code des étapes (glue)
```

- Outil : Cucumber-JVM, Gherkin français (`# language: fr`) — D-0010.
- Un fichier `.feature` par fiche, même nom.
- **Un scénario par CA**, étiqueté avec l'identifiant du CA
  (`@rapportHebdo-RG-0001-CA-01`). Aucun scénario sans CA, aucun CA validé
  sans scénario : vérifié automatiquement.
- La fiche reste la référence de ce qu'on veut ; le `.feature` en est la
  version exécutable. Le texte peut être reformulé, pas le sens : la fidélité
  est contrôlée en revue fonctionnelle. Seuls les identifiants sont vérifiés
  mécaniquement.

### Lisibilité

- Un scénario se lit sans connaître le code : jamais de JSON, de nom de classe
  ni de chemin interne. Les données sont décrites en langage métier
  (« une session lancée depuis … avec 3 prompts humains le dimanche 6 décembre
  à 10:00 ») ; le code des étapes fabrique les fichiers correspondants.
- Tableaux Gherkin quand il y a plusieurs lignes de données.

### Rédaction, validation, gel

1. Claude rédige les scénarios à partir des CA validés ; en-tête du fichier :
   `# Statut : brouillon`.
2. L'utilisateur relit et passe l'en-tête à `# Statut : validée`.
3. Un fichier `validée` est **gelé** : toute modification par Claude passe par
   une demande d'accord explicite (hook `.claude/hooks/proteger-features.js`).
   Si un scénario s'avère faux pendant l'implémentation, Claude s'arrête et le
   signale ; il ne l'adapte jamais pour faire passer le code.

### Ajout de scénarios à un fichier validé

Claude **ajoute** un scénario à un fichier `validée` sans demander d'accord,
à toute étape (liste des tests, TDD, revues), aux conditions suivantes :

- **ajout pur** : l'en-tête (statut, `Contexte`) et chaque règle, scénario ou
  tableau d'exemples existant restent identiques et dans le même ordre ; le
  hook le vérifie et demande l'accord dans tous les autres cas (modification,
  suppression, étape ajoutée dans un scénario existant, écriture par le shell) ;
- le scénario est étiqueté avec un **CA validé** de la fiche : un CA nouveau
  passe d'abord par l'étape 1 (`brouillon`, puis validation par
  l'utilisateur) ;
- l'ajout est **signalé** dans le résumé de fin de RG ou dans le rapport de
  revue, et sa fidélité au CA est contrôlée en revue fonctionnelle.

Une fois ajouté, le scénario est gelé comme les autres.

### Périmètre « bout à bout » (D-0011)

- Le scénario passe par le vrai point d'entrée de la CLI, avec les vrais
  adaptateurs travaillant sur des dossiers temporaires (sessions synthétiques,
  vrai dépôt git créé par le test, dossier central temporaire). Seuls
  l'horloge et les chemins sont injectés.
- Le code des étapes reste fin : il prépare, lance, vérifie. Une étape `Alors`
  qui ne vérifie rien est un défaut bloquant en revue technique.
- Ce qui ne s'automatise pas (ex. installation de la tâche planifiée Windows)
  fait l'objet d'une checklist manuelle dans le cadrage technique.

### Statut `testée`

Une RG passe à `testée` quand tous ses CA ont un scénario vert. C'est calculé
(exécution des scénarios + étiquettes), pas déclaré.

## 4. Liste des tests unitaires

Ne démarre que sur une fiche, un cadrage technique et des scénarios
`validés`, et **avant toute implémentation**. L'utilisateur valide en une fois
les tests unitaires de **toutes les RG** de la fonctionnalité ; l'étape 5
peut ensuite enchaîner les RG sans arrêt.

### Livrable

```
docs/tests/<nomFonctionnalite>.md   liste des tests unitaires, même nom que la fiche
```

- En-tête : titre `# <nomFonctionnalite> — tests unitaires`, ligne
  `**Statut :** brouillon | validée`, lien vers la fiche et le cadrage
  technique.
- Une section `## <id RG> — <intitulé>` par RG `validée`, dans l'ordre
  d'implémentation prévu (cf. étape 5, « Ordre »).
- Une ligne par test, en langage clair, décrivant le comportement vérifié (pas
  l'implémentation). Exemple pour RG-0001 : « une semaine contenant le
  changement d'heure dure 169 h ». La ligne peut nommer le composant visé
  (matrice de couverture du cadrage technique).
- Une RG sans test unitaire le dit et dit pourquoi (ex. « couverte par les
  scénarios seuls : simple câblage d'adaptateur »).
- Les tests unitaires portent sur les règles internes ; ils ne recopient pas
  les CA, couverts par les scénarios. La liste ne contient **pas** de
  scénarios : un scénario manquant s'ajoute au `.feature` (étape 3, « Ajout de
  scénarios ») et se signale dans la présentation de la liste.

### Rédaction et validation

1. Claude rédige la liste complète ; statut `brouillon`.
2. L'utilisateur valide, retire ou ajoute, puis passe le statut à `validée`.
   L'utilisateur contrôle **ce qui est testé** ; Claude garantit **comment**.
3. Une RG dont une question ouverte bloque l'implémentation reste dans la
   liste avec la mention « bloquée par <question> » ; ses tests seront
   présentés à nouveau quand la question sera tranchée.

### Pendant l'implémentation

Une liste `validée` est protégée par le hook `.claude/hooks/proteger-features.js`,
comme les scénarios : toute modification demande l'accord de l'utilisateur,
sauf un **ajout pur** (chaque ligne existante reste identique et dans le même
ordre ; seules des lignes nouvelles s'intercalent). Les fichiers dont le nom
commence par `_` (un modèle) et les listes en `brouillon` restent libres.

- Un test découvert en route est **ajouté** à la liste avec la mention
  « (ajouté en route) », sans arrêt, et signalé dans le résumé de fin de RG.
- **Retirer** un test prévu, ou en changer le comportement vérifié, est un
  arrêt : Claude explique et l'utilisateur décide.
- Une RG qui repasse en `brouillon` (étape 1) voit sa section repasser en
  revue : ses tests sont présentés à nouveau avant d'être implémentés.

## 5. Implémentation TDD

Ne démarre que sur une fiche, un cadrage technique, des scénarios et une
liste des tests unitaires `validés`. Se fait sur la branche
`feat/<nomFonctionnalite>` (D-0013), jamais sur `main`.

### Ordre

1. **Squelette** : projet Maven, Cucumber branché (les scénarios tournent, tous
   rouges), ArchUnit en place, build vert.
2. **Premier scénario traversant** toute la pile, sous forme minimale.
3. **RG par RG**, du domaine pur vers les adaptateurs et le lancement
   programmé.

### Liste de tests

La liste validée à l'étape 4 (`docs/tests/<nomFonctionnalite>.md`) fait foi.
Claude ne s'arrête pas avant chaque RG : il prend la section de la RG et
l'implémente. Ajout en route, retrait, RG revenue en `brouillon` : règles de
l'étape 4.

### Cycle (autonome)

1. Écrire **un** test de la liste.
2. Le lancer et laisser l'échec visible dans la session, pour la bonne raison,
   avant d'écrire le code. Un test jamais vu rouge ne compte pas.
3. Écrire le minimum pour le faire passer ; lancer tous les tests.
4. Commiter (test + code) — un commit par vert (D-0012).
5. Refactorer tests verts ; commit `refactor:` séparé.

En fin de RG, un résumé court : tests prévus / écrits / ajoutés en route,
scénarios ajoutés, commits, statut passé à `implémentée`.

La preuve du rouge repose sur la trace de session, pas sur un contrôle
mécanique. dev-journal la vérifiera plus tard ; un hook ne sera ajouté que si
les mesures montrent que la règle n'est pas tenue.

Les tests unitaires portent sur les règles internes (calcul de semaine,
dédoublonnage…), ils ne recopient pas les CA : les CA sont couverts par les
scénarios.

### Rouge autorisé, rouge interdit

- **Jamais de commit avec un test unitaire ou ArchUnit rouge.**
- Les scénarios bout à bout, eux, sont rouges par construction tant que la
  fonctionnalité n'est pas finie : ils tournent dans une commande dédiée et ne
  bloquent pas le build pendant l'étape 5. Leur nombre de verts est suivi.

### Arrêts obligatoires

Claude s'arrête et explique sans contourner, quand :
- un scénario validé semble faux ;
- un test de la liste validée devrait être retiré ou changer de sens ;
- une règle non écrite apparaît (elle est ajoutée à la fiche en `brouillon`) ;
- une décision technique non prévue au cadrage est nécessaire (nouvelle
  bibliothèque, nouveau port, nouveau pattern) : ajout dans `decisions.md` en
  `proposée`, puis attente ;
- un test existant devrait être modifié pour faire passer du code.

### Statut et fin d'étape

- Claude passe une RG à `implémentée` quand son code est livré et ses tests
  unitaires verts.
- L'étape est finie quand : 28/28 scénarios verts (ils rejoignent alors le
  build), tests unitaires et ArchUnit verts, build vert, toutes les RG au moins
  `implémentée`. On passe à la revue technique.

### Sessions

Une session Claude Code par lot cohérent de RG, ouverte par l'utilisateur.
Chaque session repart de `CLAUDE.md`, de la fiche, du cadrage technique et de
`git log`. Pas de sous-agent sans demande explicite.

## 6. Revue technique

Ne démarre que quand l'étape 5 est finie. Se fait dans une **nouvelle
session** (pas un sous-agent), qui ne lit que les livrables : le diff de
`feat/<nomFonctionnalite>` contre `main`, le cadrage technique,
`decisions.md`, `CLAUDE.md`.

### D'abord les outils (D-0014, D-0015)

Build, tests unitaires, scénarios, ArchUnit, PIT (mutation testing sur le
domaine et l'application). Un mutant survivant est un constat `test-faible`.
Le modèle ne relit qu'une fois les outils au vert ou leurs écarts notés.

### Checklist du modèle

- exceptions non envisagées : fichier illisible ou verrouillé, `git` absent,
  encodage, changement d'heure, écriture interrompue, dossier central
  inaccessible, entrée inattendue ;
- hexagone au-delà d'ArchUnit (logique métier dans un adaptateur…) ;
- tests faibles : vérifient l'implémentation au lieu du comportement, étape
  `Alors` qui ne vérifie rien ;
- décisions et hors périmètre respectés ;
- lisibilité et nommage.

Un scénario manquant (CA validé mal couvert) s'ajoute sans accord, par ajout
pur (étape 3, « Ajout de scénarios ») ; il peut servir de preuve rouge d'un
constat et est mentionné dans le rapport.

## 7. Revue fonctionnelle

Ne démarre qu'après la revue technique, sur le code stabilisé.

1. **Fidélité des scénarios** : Claude compare chaque CA à son scénario
   (même sens, même données significatives) et présente l'écart ; l'utilisateur
   juge.
2. **Recette réelle** : la fonctionnalité est exécutée sur les vraies données
   de l'utilisateur (le résultat reste en local) ; l'utilisateur lit le
   résultat et juge s'il est juste, lisible et utile.
3. **Hors périmètre** respecté.
4. L'utilisateur passe les RG à `vérifiée`. La branche est ensuite mergée dans
   `main` (`--no-ff`, D-0013), **toujours par une pull request**, jamais en
   local (D-0021) : Claude pousse la branche et ouvre la pull request ;
   l'utilisateur la merge.

## Constats de revue (étapes 6 et 7)

### Rapport

Chaque revue produit un fichier versionné `docs/revues/<nomFonctionnalite>-tech.md`
ou `-fonc.md` (modèle : `docs/revues/_modele.md`). Un constat :
identifiant (`<nomFonctionnalite>-TECH-NN` ou `-FONC-NN`, jamais réutilisé),
gravité, catégorie, localisation, preuve, décision.

- **Gravité** : `bloquant` | `majeur` | `mineur`.
- **Catégorie** (liste stable, c'est ce que dev-journal agrège) :
  `exception-non-geree`, `test-faible`, `fuite-hexagone`, `hors-perimetre`,
  `decision-non-respectee`, `regle-mal-interpretee`, `lisibilite`,
  `scenario-infidele`, `resultat-inutile`, `autre`. Beaucoup de `autre` =
  catégorie manquante à créer.
- **Décision** : `corrigé` | `accepté` | `rejeté` | `à discuter`.

### Preuve et correction

- Un constat `bloquant` ou `majeur` est **démontré par un test qui échoue**.
  Indémontrable → `à discuter`, jamais `bloquant`.
- Si la correction ne demande **aucune décision technique ou fonctionnelle
  importante** (pas de RG modifiée, pas de nouvelle décision, pas de
  changement de comportement visible non prévu) : Claude **corrige
  directement**, en TDD sur la branche (le test de preuve est le rouge),
  commit `fix:` avec `Refs:` vers la RG et le constat. Il le consigne dans le
  rapport ; l'utilisateur le voit au résumé.
- Sinon : arrêt, présentation du constat et des options, décision de
  l'utilisateur. Un constat qui touche une RG renvoie à l'étape 1 (la RG
  repasse en `brouillon`).

### Boucle d'amélioration

Une catégorie qui revient d'une fonctionnalité à l'autre devient une règle du
`CLAUDE.md` ou un skill. C'est l'objectif de dev-journal.

## Plusieurs fonctionnalités en parallèle

Plusieurs fonctionnalités peuvent être en cours en même temps, chacune dans
sa session, toutes à des étapes différentes, sur le même dossier de travail.

### Une session, un sujet

- Une session porte sur **une** fonctionnalité, ou sur le workflow lui-même.
  Claude identifie ce sujet dès la première demande.
- Une demande qui porte sur une autre fonctionnalité que celle de la session
  est un **arrêt** : Claude signale l'écart et demande confirmation avant
  d'agir. Le message était peut-être destiné à une autre session.

### Fichiers des autres

- Claude ne modifie ni ne commite les fichiers d'une autre fonctionnalité
  (fiche, cadrage technique, liste des tests, `.feature`, code), même
  présents et modifiés dans le dossier de travail.
- `git add` nomme les fichiers un par un, jamais `-A` ni `.` ; avant un
  commit, Claude vérifie que chaque fichier relève du sujet de la session.
- Fichiers communs (`CONTEXT.md`, `decisions.md`, `workflow.md`,
  `session-format.md`) : la session n'y touche que ce qui relève de son
  sujet. Un identifiant (`D-XXXX`…) se choisit en relisant le fichier juste
  avant de l'écrire : une autre session a pu prendre le suivant.

### Une fonctionnalité qui en touche une autre

- Le besoin est noté en question ouverte dans la fiche de la fonctionnalité
  qui le porte. La RG de l'autre fiche n'est modifiée qu'avec l'accord de
  l'utilisateur ; elle repasse en `brouillon` et l'historique de sa fiche
  cite la fonctionnalité demandeuse.
- Si l'autre fonctionnalité est déjà mergée, la RG rouverte est réimplémentée
  sur la branche de la fonctionnalité demandeuse, et suit ses étapes 3 à 7
  (scénario ajouté, tests dans sa liste, revues).
