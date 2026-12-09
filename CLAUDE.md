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
6. **TDD** : avant chaque RG, s'arrêter et faire valider la liste des tests
   unitaires prévus (une ligne par comportement). Puis, en autonomie : un test
   à la fois ; le lancer et laisser son échec visible avant d'écrire le code ;
   le minimum pour passer ; refactor tests verts. Test ajouté en route :
   le signaler dans le résumé de fin de RG.
7. **Commits** (D-0012) : `<type>: <résumé>` + `Refs: <id RG>` ; un commit à
   chaque vert ; refactor à part ; jamais avec un test unitaire rouge.
8. **Branches** (D-0013) : le code se fait sur `feat/<nomFonctionnalite>`,
   jamais sur `main`.
9. **Décision technique non prévue** (bibliothèque, port, pattern) : l'ajouter
   à `decisions.md` en `proposée` et attendre.
10. **Pas de sous-agent** sans demande explicite de l'utilisateur.
11. **Revues** (étapes 5 et 6) : un constat bloquant ou majeur est démontré
    par un test qui échoue, sinon il est `à discuter`. Correction directe en
    TDD si elle ne demande aucune décision technique ou fonctionnelle
    importante ; sinon arrêt et décision de l'utilisateur. Chaque constat est
    consigné dans `docs/revues/` avec sa catégorie.
12. **Jamais de vraies sessions dans les tests** : elles contiennent des
    données personnelles. Jeux de test synthétiques uniquement.

## Pièges connus

- Écrire tout contenu contenant des barres obliques inverses (chemins
  Windows) avec l'outil d'écriture ou d'édition directe, **jamais via un
  script shell** : `\a`, `\b`… y deviennent des caractères de contrôle
  (incident du 2026-12-09 sur rapportHebdo-RG-0010-CA-03).

## Commandes

À compléter au squelette Maven (build, tests unitaires, scénarios, index).
