# dev-journal

CLI Java 25 (Maven, architecture hexagonale, sans Spring) qui produit chaque
semaine un bilan markdown du travail fait avec Claude Code. Tout est
déterministe : aucun appel à un modèle dans le produit.

## Où trouver quoi

- `docs/workflow.md` : les étapes et leurs règles. **Le lire avant d'agir** et
  situer la demande : quelle étape, quelle fonctionnalité.
- `docs/CONTEXT.md` : glossaire et index des RG (index généré, ne pas éditer).
- `docs/features/<nom>.md` : RG et CA, la référence fonctionnelle.
- `docs/tech/<nom>.md` et `docs/decisions.md` : conception et décisions.
- `docs/tests/<nom>.md` : liste des tests unitaires validée (étape 4).
- `docs/session-format.md` : format observé des sessions Claude Code.
- `docs/revues/` : rapports de revue et leurs constats catégorisés.

## Règles impératives

1. **Seul l'utilisateur valide.** Claude ne pose jamais les statuts `validée`
   (fiche, RG, scénarios, cadrage), `vérifiée` (RG) ni `retenue` (décision).
2. **Une RG validée ne se réinterprète pas.** Ambiguïté ou contrainte
   technique : la signaler ; si l'utilisateur accepte de la modifier, elle
   repasse en `brouillon`.
3. **Une question ouverte bloque** les RG qu'elle cite. Ne pas la trancher.
4. **Le hors périmètre n'est pas implémenté**, même si c'est simple.
5. **Les scénarios validés sont gelés.** Ne jamais adapter un scénario ni un
   test existant pour faire passer le code : s'arrêter et expliquer.
   Exception : **ajouter** un scénario (ajout pur, étiqueté avec un CA validé)
   ne demande pas d'accord ; le signaler dans le résumé ou le rapport de revue.
6. **Liste des tests unitaires** (étape 4) : avant tout code, rédiger
   `docs/tests/<nom>.md` pour toutes les RG (une ligne par comportement) et
   la faire valider en une fois. Puis **TDD** en autonomie, sans arrêt par
   RG : un test à la fois ; le lancer et laisser son échec visible avant
   d'écrire le code ; le minimum pour passer ; refactor tests verts. Test
   ajouté en route : l'ajouter à la liste et le signaler dans le résumé de fin
   de RG. Retirer un test prévu : s'arrêter.
7. **Commits** (D-0012) : `<type>: <résumé>` + `Refs: <id RG>` ; un commit à
   chaque vert ; refactor à part ; jamais avec un test unitaire rouge.
8. **Branches** (D-0013, D-0021) : le code se fait sur
   `feat/<nomFonctionnalite>`, jamais sur `main`. **Jamais de merge local
   dans `master`** : tout merge passe par une pull request sur GitHub, que
   l'utilisateur merge.
9. **Décision technique non prévue** (bibliothèque, port, pattern) : l'ajouter
   à `decisions.md` en `proposée` et attendre.
10. **Pas de sous-agent** sans demande explicite de l'utilisateur.
11. **Revues** (étapes 6 et 7) : un constat bloquant ou majeur est démontré
    par un test qui échoue, sinon il est `à discuter`. Correction directe en
    TDD si elle ne demande aucune décision technique ou fonctionnelle
    importante ; sinon arrêt et décision de l'utilisateur. Chaque constat est
    consigné dans `docs/revues/` avec sa catégorie.
12. **Jamais de vraies sessions dans les tests** : elles contiennent des
    données personnelles. Jeux de test synthétiques uniquement.
13. **Une session, un sujet** (plusieurs fonctionnalités en parallèle) : une
    demande sur une autre fonctionnalité que celle de la session est un
    arrêt, à confirmer. Ne jamais modifier ni commiter les fichiers d'une
    autre fonctionnalité ; `git add` fichier par fichier, jamais `-A` ni `.`.

## Pièges connus

- Écrire tout contenu contenant des barres obliques inverses (chemins
  Windows) avec l'outil d'écriture ou d'édition directe, **jamais via un
  script shell** : `\a`, `\b`… y deviennent des caractères de contrôle
  (incident du 2026-12-09 sur rapportHebdo-RG-0010-CA-03).

## Commandes

Maven Wrapper (D-0008) : `.\mvnw.cmd` sous PowerShell, `./mvnw` sous bash.

| But | Commande | Remarque |
|---|---|---|
| Build complet | `.\mvnw.cmd verify` | compile (`-Xlint:all -Werror`), tests unitaires + ArchUnit, jar `target/dev-journal.jar` + `dev-journal.cmd`, puis scénarios (`ScenariosIT`) et `LivraisonIT`, puis complexité PMD (D-0026, `pmd-regles.xml`) ; doit rester vert |
| Tests unitaires + ArchUnit | `.\mvnw.cmd test` | ArchUnit : `dev.journal.architecture.HexagoneTest` |
| Un test | `.\mvnw.cmd test -Dtest=NomDuTest` | |
| Scénarios bout à bout | `.\mvnw.cmd verify` | dans le build depuis 28/28 verts : un scénario rouge le casse ; résumé `N scenarios (…)` ; rapport HTML `target/cucumber/rapport.html` |
| Un scénario | `.\mvnw.cmd verify "-Dcucumber.filter.tags=@rapportHebdo-RG-0001-CA-01"` | |
| Mutation testing (PIT) | `.\mvnw.cmd test-compile pitest:mutationCoverage` | revue technique ; `domaine` et `application` ; rapport `target/pit-reports/index.html` |
| Index des RG | — | générateur pas encore écrit |

Code d'étapes Cucumber : package `dev.journal.bout_a_bout` (suite `ScenariosIT`).
La console Windows affiche mal les accents de la sortie des tests ; le rapport
HTML est juste.
