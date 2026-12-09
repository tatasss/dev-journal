# Workflow de dev

Document vivant. Étapes : 1. cadrage fonctionnel → 2. cadrage technique →
3. scénarios bout à bout → 4. implémentation TDD → 5. revue technique →
6. revue fonctionnelle. Étapes 1 à 3 définies pour l'instant.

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
| `implémentée` | code livré, tests unitaires verts | implémentation |
| `testée` | tous ses CA couverts par un test bout à bout vert | tests bout à bout |
| `vérifiée` | confirmée en revue fonctionnelle | revue fonctionnelle |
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
TDD : rouges au départ, chaque cycle de l'étape 4 en rapproche un du vert.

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
