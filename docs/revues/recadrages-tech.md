# recadrages — Revue technique

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ 0ba98dc (corrections jusqu'à 6a27849, voir chaque constat)
**Outils :** au départ : build ✓ · tests ✓ (456) · scénarios 80/80 · ArchUnit ✓ · PIT 96 % (339/353 tués, 1 sans couverture, lignes 721/732). Après la première série de corrections : build ✓ · tests ✓ (470, dont 2 preuves désactivées) · scénarios 80/80 · ArchUnit ✓ · PIT 99 % (351/354 tués, lignes 720/731 ; restent les 3 mutants de TECH-09). Après les décisions de l'utilisateur : build ✓ · tests ✓ (475, aucun désactivé) · scénarios 81/81 · ArchUnit ✓ · PIT 99 % (351/354 tués, lignes 720/731 ; restent les 3 mutants acceptés de TECH-09)

Livrables relus : `git diff master...feat/recadrages`, `docs/tech/recadrages.md`,
`docs/decisions.md`, `CLAUDE.md`. La fiche `docs/features/recadrages.md`, la
liste `docs/tests/recadrages.md` et `docs/session-format.md` ont été lues dans
le diff, pour vérifier une RG ou un test cité.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 4 | 0 | 0 | 0 |
| mineur | 5 | 5 | 0 | 0 |

PIT a laissé 14 mutants non tués dans `domaine` et `application` : 11 sont tués
par les tests ajoutés (TECH-04) ; 2 sont équivalents et 1 sans couverture
(TECH-09, accepté).

Décisions de l'utilisateur du 2026-12-10, transmises par la session qui a
lancé la revue, citées telles quelles : « 7c, 8 je prefere masquer l'ensemble
de la secret (pas utile dans un rapport), 11b, le reste accepté ». RG-0015,
précisée pour TECH-08, a été revalidée par l'utilisateur avant la correction ;
TECH-12 est renvoyé à la revue fonctionnelle.

Les preuves rouges des constats en attente de décision ont été commitées
désactivées (`@Disabled("recadrages-TECH-NN : …")`). Les deux (TECH-07,
TECH-08) ont été réactivées comme premier rouge de leur correction ; il n'en
reste aucune. Les tests ajoutés figurent dans `docs/tests/recadrages.md` avec
la mention « ajouté en revue technique ». Un scénario a été ajouté
(RG-0015-CA-03, ajout pur). Aucun scénario ni test existant n'a été modifié.

Documents revalidés par l'utilisateur le 2026-12-10 : `docs/tech/recadrages.md`
(TECH-07) et D-0024 (TECH-11), commit 1c2eded ; RG-0015 (TECH-08), commit
ea2431e.

## Constats

### recadrages-TECH-01 — Refus de hook sans commande entre crochets : message perdu

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `JsonlSourceJournaux.java`, `resultat` ; RG-0004, RG-0012
- **Constat :** le cadrage (« Lecture ») et la liste de tests validée prévoient
  qu'un message de hook sans commande entre crochets (observé : 1 sur 21) donne
  le hook « inconnu » **et le message entier**. Le code ne gardait le message
  que s'il trouvait `[…]: ` : sinon le refus était écrit « raison « inconnue » »
  et la raison donnée par le hook disparaissait du relevé. Le test prévu dans
  la liste (« un refus par hook sans commande entre crochets… ») n'avait pas
  été écrit.
- **Preuve :** `JsonlSourceJournauxTest.hook_sans_commande_entre_crochets`
  (rouge : `Optional` vide au lieu du message).
- **Décision :** corrigé (commit fb5f4b6).
- **Décision importante requise :** non

### recadrages-TECH-02 — Un code de sortie au-delà d'un `int` fait échouer tout le relevé

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `JsonlSourceJournaux.java`, `resultat` (`Integer.parseInt`) ; RG-0014, RG-0012
- **Constat :** `Exit code 3221225477` (0xC0000005, violation d'accès sous
  Windows, forme que Node rapporte en non signé) levait
  `NumberFormatException`, non rattrapée par `LectureJsonl.parcourir` : une
  seule ligne de ce genre faisait échouer la lecture de **toutes** les
  sessions, donc la commande.
- **Preuve :** `JsonlSourceJournauxTest.code_de_sortie_windows` (rouge :
  `NumberFormatException` remontée par `journaux()`).
- **Décision :** corrigé (commit 0684f2f). Le code est un `long` dans
  `Resultat.EchecCommande` et `Signal.CommandeEnEchec` ; le motif lit au plus
  18 chiffres : au-delà, ce n'est plus un code de sortie et le résultat est une
  erreur d'outil, sans exception. RG-0014 est appliquée à la lettre (code non
  nul → commande en échec) ; aucun test existant modifié.
- **Décision importante requise :** non

### recadrages-TECH-03 — Motif sans projet connu : portée « plusieurs projets () »

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `Recurrence.java`, `portee` ; RG-0009, RG-0012
- **Constat :** une session sans répertoire de lancement est analysée, sans
  projet (choix validé de la liste des tests). Un motif dont aucune session
  n'a de projet avait pour titre `… — 1 occurrence, 1 session, 1 semaine,
  plusieurs projets ()`.
- **Preuve :** `RecurrenceTest.portee_sans_projet` (rouge : `plusieurs projets ()`).
- **Décision :** corrigé (commit 3063448) : « inconnu », comme la ligne
  d'occurrence de la même session et selon RG-0012 (information manquante).
- **Décision importante requise :** non

### recadrages-TECH-04 — Mutants survivants : cas limites non testés

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `Programme.segments` (l. 62-63), `Contexte.de` (l. 25, 31),
  `Citation.de` (l. 15-16), `NombreDeSemaines.lire` (l. 18),
  `JournalSession.titreAffiche`, `InstructionsRepetees.Candidat.idSession`
- **Constat :** 11 mutants survivaient : `&&` collé à la commande suivante,
  `&` final ; réponse ou outil en tête de journal ; « [secret masqué] » en tête
  coupé par la limite ou finissant pile à la limite ; `--semaines 1` ; titre
  généré seul ; sessions d'une instruction répétée. Le code était juste : ce
  sont les tests qui ne fixaient pas ces cas.
- **Preuve :** rapport PIT (mutants `SURVIVED`).
- **Décision :** corrigé (commit ea98a80) : 9 tests ajoutés (`ProgrammeTest`,
  `ContexteTest`, `CitationTest`, `NombreDeSemainesTest`, `RecurrenceTest`,
  nouveau `JournalSessionTest`), verts dès l'écriture puisqu'ils fixent un
  comportement existant ; PIT confirme qu'ils tuent ces mutants.
- **Décision importante requise :** non

### recadrages-TECH-05 — Six appels git par session analysée

- **Gravité :** mineur
- **Catégorie :** autre (performance)
- **Localisation :** `ProduireReleve.produire` ; RG-0001
- **Constat :** `rattachement.projetDesigne` lance `git rev-parse` à chaque
  appel ; il était appelé six fois par session analysée (trois fois par
  `projets(analysees)`, puis dans `extraits`, `sessionsCitees`,
  `projetsDesSessions`). Le cadrage prévoit une seule lecture et un `git log`
  par dépôt.
- **Preuve :** lecture du code (mineur, sans test).
- **Décision :** corrigé (commit d407133, refactor) : le projet de chaque
  session analysée est calculé une fois. Tests et scénarios inchangés et verts.
- **Décision importante requise :** non

### recadrages-TECH-06 — `switch` sur un type scellé avec une branche par défaut

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `MarkdownReleve.Redaction.detail`
- **Constat :** `default -> ""` sur `Signal` (scellé, cinq cas tous traités) :
  un signal ajouté plus tard serait écrit vide sans que le compilateur le
  signale.
- **Preuve :** lecture du code.
- **Décision :** corrigé (commit ac729fd, refactor).
- **Décision importante requise :** non

### recadrages-TECH-07 — Un prompt de plusieurs lignes coupe le titre de son motif

- **Gravité :** majeur
- **Catégorie :** lisibilite (du relevé)
- **Localisation :** `MarkdownReleve.Redaction.libelle`, `categorie`, `detail` ; RG-0011, RG-0010
- **Constat :** les citations `> **Prompt :**` gardent les sauts de ligne
  (prévu), mais les titres de motif `### « … »` (recadrage par le texte,
  instruction répétée) et les lignes d'occurrence (message d'erreur, commande,
  message de refus) recopient le texte tel quel. Un prompt `non⏎garde le nom
  Semaine` donne le titre `### « non` suivi d'un paragraphe
  `garde le nom Semaine » — 1 occurrence…`. Les prompts de plusieurs lignes et
  les messages d'erreur de plusieurs lignes sont courants. Une ligne vide dans
  le texte casse aussi la liste des occurrences.
- **Preuve :** `MarkdownReleveTest.titre_de_motif_sur_une_ligne`, rouge, commité
  désactivé (commit 2c42ad6).
- **Décision :** corrigé (commit 27a31c6), option (c) choisie par
  l'utilisateur le 2026-12-10 : hors citation, chaque saut de ligne devient
  « ⏎ » ; dans une citation, les lignes restent dans la citation. Preuve
  réactivée, plus deux tests (`saut_de_ligne_hors_citation`,
  `message_d_erreur_sur_une_ligne`). Format du relevé complété dans
  `docs/tech/recadrages.md`, repassé en brouillon pour revalidation.
- **Décision importante requise :** oui (tranchée) → la forme d'un texte de plusieurs
  lignes hors citation : (a) sauts de ligne remplacés par une espace, comme le
  titre affiché d'une session (rapportHebdo-RG-0007) — proposé ; (b) première
  ligne seulement, suivie de « … » ; (c) sauts de ligne remplacés par « ⏎ ». Le
  format du relevé (cadrage, RG-0011) ne le dit pas.

### recadrages-TECH-08 — Une valeur de secret entre guillemets n'est masquée que jusqu'à la première espace

- **Gravité :** majeur
- **Catégorie :** autre (RG ambiguë)
- **Localisation :** `Masquage.REGLES` (règle du nom évocateur, `\S+`) ; RG-0015
- **Constat :** « la valeur qui suit un nom évocateur » est lue comme la suite
  de caractères jusqu'au prochain blanc. `password="ma phrase secrète" ensuite`
  donne `password=[secret masqué] phrase secrète" ensuite` : la fin du secret
  reste lisible dans le relevé. À l'inverse, un guillemet ou une virgule collés
  à la valeur sont avalés (`token: "abc", suite` → `token: [secret masqué]
  suite`), sans perte d'information sensible.
- **Preuve :** `MasquageTest.valeur_entre_guillemets`, rouge, commité désactivé
  (commit c220175).
- **Décision :** corrigé (commit 6a27849). Tranché par l'utilisateur le
  2026-12-10 (« je prefere masquer l'ensemble de la secret (pas utile dans un
  rapport) ») : proposition retenue. RG-0015 précisée, avec RG-0015-CA-03
  (commit c8bec25), revalidée par l'utilisateur (commit ea2431e). Preuve
  réactivée comme premier rouge, deux tests ajoutés, scénario de
  RG-0015-CA-03 ajouté (commit 6eae5ec).
- **Décision importante requise :** oui (tranchée) → RG-0015 ne définit pas la fin d'une
  valeur ; la préciser la renvoie à l'étape 1 (brouillon). Proposition : une
  valeur qui commence par `"` ou `'` va jusqu'au guillemet fermant (inclus) sur
  la même ligne, sinon jusqu'au prochain blanc.

### recadrages-TECH-09 — Mutants équivalents et sans couverture

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** `Contexte.de` l. 21, `Texte.limite` l. 12, `Resultat.Origine.libelle`
- **Constat :** `index < size` → `<=` (l. 21) ne change rien tant que la
  position cherchée est dans le journal, ce qui est toujours le cas ;
  `longueur > limite` → `>=` (l. 12) donne la même sous-chaîne. `libelle()`
  n'est appelé que par `MarkdownReleve`, adaptateur hors du périmètre de PIT,
  où `MarkdownReleveTest` le vérifie.
- **Preuve :** rapport PIT ; mutants équivalents par lecture.
- **Décision :** accepté par l'utilisateur le 2026-12-10 (deux mutants
  équivalents ; `libelle` couvert par le test de l'adaptateur).
- **Décision importante requise :** non

### recadrages-TECH-10 — Message de hook vide traité comme raison absente

- **Gravité :** mineur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `JsonlSourceJournaux.resultat` ; commit 3d1a223 (étape 5) ; RG-0004, RG-0012
- **Constat :** `[node "…/bloquer-git.js"]: ` suivi de rien (ou de blancs)
  donne un refus du hook `bloquer-git` « raison « inconnue » ». Forme non
  observée dans `session-format.md`, choisie en route. Elle est cohérente avec
  RG-0012-CA-02 (« refus par hook sans raison donnée »), mais RG-0012 parle
  d'information **manquante**, pas vide.
- **Preuve :** non démontré (pas d'écart avec une RG).
- **Décision :** accepté par l'utilisateur le 2026-12-10 (cohérent avec
  RG-0012-CA-02).
- **Décision importante requise :** non

### recadrages-TECH-11 — `EtapesRecadrages` dépend de la classe d'étapes de rapportHebdo

- **Gravité :** mineur
- **Catégorie :** decision-non-respectee
- **Localisation :** `EtapesRecadrages` (constructeur, `session_intitulee`,
  `session_reprise`, `sessions_numerotees`, `sessionAuBesoin`) ; D-0024
- **Constat :** D-0024 met l'état **et les aides communes** (« sessions »…)
  dans `Monde`, injecté dans les deux classes d'étapes. `EtapesRecadrages`
  reçoit en plus `EtapesRapportHebdo` par injection et appelle ses méthodes
  d'étapes (`une_session_lancee_depuis`, `recoit_le_titre`,
  `une_session_issue_de`). Un renommage dans les étapes de rapportHebdo casse
  donc les scénarios de recadrages, ce que D-0024 voulait éviter.
- **Preuve :** lecture du code ; aucun test ne peut le montrer.
- **Décision :** accepté, option (b) choisie par l'utilisateur le 2026-12-10 :
  l'injection reste, D-0024 est complétée (commit 3e8e5b4) et repassée en
  `proposée` jusqu'à ce que l'utilisateur la retienne.
- **Décision importante requise :** oui (tranchée) → (a) déplacer ces trois aides dans
  `Monde`, ce qui modifie `EtapesRapportHebdo`, fichier de rapportHebdo
  (règle 13 : accord requis) ; (b) garder l'injection et compléter D-0024.

### recadrages-TECH-12 — « Session reprise » simulée par une session dupliquée

- **Gravité :** mineur
- **Catégorie :** scenario-infidele
- **Localisation :** `EtapesRecadrages.session_reprise` ; scénarios RG-0007
- **Constat :** l'étape « une session … reprise depuis la session …, dont
  elle recopie les entrées » écrit une entrée `derived-from` avec
  `via: "fork"`. `session-format.md` observe `resume` (7 cas) comme `via`
  distinct, et ne cite que `fork`, `clear` et `launch` parmi les sessions qui
  recopient des entrées. Le code ne lit pas `via` (dédoublonnage par `uuid`),
  donc le comportement testé est le bon ; c'est la forme simulée qui ne
  correspond pas au mot « reprise ».
- **Preuve :** non démontré.
- **Décision :** accepté par l'utilisateur le 2026-12-13 (voir aussi
  recadrages-FONC-02). Observé le 2026-12-13 sur les sessions présentes
  (`docs/session-format.md`) : les 7 liens `resume` désignent la session
  elle-même ; une reprise continue le même fichier et ne recopie aucune
  entrée dans une autre session. Un scénario `via: "resume"` qui recopie des
  entrées serait plus infidèle encore ; le comportement testé (dédoublonnage
  par `uuid`) est celui des sessions qui recopient réellement (`fork`,
  `clear`, `launch`). Le mot « reprise » des CA RG-0002-CA-05 et
  RG-0007-CA-01 reste une imprécision mineure, gardée pour ne pas rouvrir
  des CA validés.
- **Décision importante requise :** non

### recadrages-TECH-13 — Code de sortie négatif lu comme une erreur d'outil

- **Gravité :** mineur
- **Catégorie :** exception-non-geree
- **Localisation :** `JsonlSourceJournaux.EXIT_CODE` ; RG-0014
- **Constat :** `Exit code -1073741819` (code Windows signé, possible avec
  PowerShell) ne correspond pas au motif `\d+` : le résultat devient une erreur
  d'outil, pas une commande en échec. Forme non observée (les 134 cas observés
  sont positifs).
- **Preuve :** non démontré (forme non observée).
- **Décision :** corrigé (commit 6ee6b1c) : proposition `-?\d` acceptée par
  l'utilisateur le 2026-12-10, test `code_de_sortie_negatif` (rouge : erreur
  d'outil) puis correction.
- **Décision importante requise :** non

### recadrages-TECH-14 — Textes de présentation dans le domaine

- **Gravité :** mineur
- **Catégorie :** fuite-hexagone
- **Localisation :** `Recurrence.portee` (« plusieurs projets (…) »,
  « inconnu »), `Categorie` (titres), `Resultat.Origine.libelle`
- **Constat :** le cadrage décrit `Releve` comme un « contenu calculé,
  indépendant du format », mais le domaine produit des libellés français que
  seul `MarkdownReleve` affiche. ArchUnit ne le voit pas (aucune dépendance
  interdite). Sans effet aujourd'hui (un seul format).
- **Preuve :** non démontré.
- **Décision :** accepté par l'utilisateur le 2026-12-10, tant qu'il n'y a
  qu'un format (sinon, déplacer ces libellés dans `MarkdownReleve`).
- **Décision importante requise :** non

## Checklist sans constat

- **Exceptions** : fichier verrouillé ou illisible (compté, RG-0012) ; écriture
  par fichier temporaire puis déplacement atomique (`EcritureAtomique`) ;
  fichier de relevé qu'on ne peut pas supprimer (compté à part) ; changement
  d'heure (`Periode` en dates locales) ; encodage (UTF-8 tolérant de
  `LectureJsonl`).
- **Hexagone** : `domaine.recadrages` sans I/O ; la traduction du JSONL reste
  dans `JsonlSourceJournaux` ; ArchUnit vert.
- **Décisions** : D-0022 (sous-packages, trois ports, code partagé sans
  changement de comportement : tests de rapportHebdo inchangés et verts),
  D-0023 (filtre d'étiquettes vide en fin d'étape 5), D-0025 (`CommitDetaille`,
  `Commit` inchangé) respectées.
- **Hors périmètre** : `LancementProgramme` et `programme` non modifiés
  (RG-0013) ; aucune écriture du registre des noms de rapportHebdo.
- **Étapes `Alors`** : chacune vérifie une ligne précise du relevé ou de
  l'écran et échoue si la section est absente (`section`, `occurrence`,
  `modeDEmploi` font une assertion) ; aucune étape vide.
