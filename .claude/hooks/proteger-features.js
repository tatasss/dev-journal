// Hook PreToolUse : protège les livrables validés que Claude ne doit pas réécrire seul
// (docs/workflow.md) :
// - les scénarios bout à bout : fichier .feature dont l'en-tête porte « # Statut : validée »
//   (étape 3) ;
// - les listes de tests unitaires : fichier docs/tests/*.md portant la ligne
//   « **Statut :** validée » (étape 4).
// Toute modification d'un tel fichier déclenche une demande d'accord à l'utilisateur. Un
// fichier en brouillon, ou nouveau, reste modifiable librement.
// Exception : un ajout pur par Edit, Write ou MultiEdit passe sans demande.
// - .feature : l'en-tête et chaque bloc existant (règle, scénario, exemples) restent
//   identiques et dans le même ordre ; seuls des blocs nouveaux sont intercalés.
// - liste de tests : chaque ligne existante reste identique et dans le même ordre ; seules
//   des lignes nouvelles sont intercalées (tests ajoutés en route, nouvelles sections).
const fs = require("fs");
const path = require("path");

const FEATURE_VALIDEE = /^#\s*Statut\s*:\s*validée\s*$/im;
const LISTE_VALIDEE = /^\*\*Statut\s*:\*\*\s*validée\s*$/im;
// Commandes shell susceptibles d'écrire, déplacer ou supprimer un fichier.
const ECRITURE_SHELL = /(>|\btee\b|\bsed\s+-i|\brm\b|\bmv\b|\bcp\b|\bperl\s+-[a-z]*i|\bpython|\bnode\b|\bgit\s+(checkout|restore|reset|stash|apply|rm|mv)\b|Set-Content|Out-File|Remove-Item|Move-Item|Copy-Item)/i;
// Commande shell qui cite un fichier protégeable.
const CIBLE_SHELL = /\.feature\b|docs[\\/]+tests\b/i;
// Lignes qui ouvrent un bloc : étiquettes, règle, scénario, plan, exemples.
const DEBUT_BLOC = /^(@|Règle\s*:|Rule\s*:|Scénario\s*:|Scenario\s*:|Plan du scénario\s*:|Scenario Outline\s*:|Exemples\s*:|Examples\s*:)/;

function demander(raison) {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: {
      hookEventName: "PreToolUse",
      permissionDecision: "ask",
      permissionDecisionReason: raison,
    },
  }));
  process.exit(0);
}

function lire(fichier) {
  try { return fs.readFileSync(fichier, "utf8"); } catch { return null; }
}

// Nature du fichier : "feature", "liste" (docs/tests/*.md hors modèle) ou null.
function nature(fichier) {
  if (fichier.endsWith(".feature")) return "feature";
  const normalise = fichier.replace(/\\/g, "/");
  if (/(^|\/)docs\/tests\/[^/]+\.md$/i.test(normalise) && !path.basename(normalise).startsWith("_")) return "liste";
  return null;
}

function estValide(fichier) {
  const genre = nature(fichier);
  if (!genre) return false;
  const contenu = lire(fichier);
  if (contenu === null) return false; // inexistant : brouillon, autorisé
  return (genre === "feature" ? FEATURE_VALIDEE : LISTE_VALIDEE).test(contenu);
}

function lignesUtiles(contenu) {
  return contenu.split(/\r?\n/).map((l) => l.trimEnd()).filter((l) => l.trim() !== "");
}

// Vrai si `petite` est une sous-suite de `grande` (mêmes éléments, même ordre).
function estSousSuite(petite, grande) {
  let i = 0;
  for (const e of grande) {
    if (i < petite.length && e === petite[i]) i++;
  }
  return i === petite.length;
}

// Découpe un .feature en en-tête (tout ce qui précède le premier bloc) et en blocs.
// Un bloc commence à une ligne DEBUT_BLOC, sauf si la ligne non vide précédente est
// une ligne d'étiquettes (les étiquettes restent avec leur règle ou leur scénario).
function decouper(contenu) {
  const entete = [];
  const blocs = [];
  let courant = null;
  let precedenteEtiquette = false;
  for (const ligne of lignesUtiles(contenu)) {
    const nue = ligne.trim();
    if (DEBUT_BLOC.test(nue) && !precedenteEtiquette) {
      courant = [];
      blocs.push(courant);
    }
    (courant || entete).push(ligne);
    precedenteEtiquette = nue.startsWith("@");
  }
  return { entete: entete.join("\n"), blocs: blocs.map((b) => b.join("\n")) };
}

// Vrai si `apres` ne fait qu'ajouter à `avant`, selon la nature du fichier.
function estAjoutPur(genre, avant, apres) {
  if (genre === "liste") return estSousSuite(lignesUtiles(avant), lignesUtiles(apres));
  const a = decouper(avant);
  const b = decouper(apres);
  return a.entete === b.entete && estSousSuite(a.blocs, b.blocs);
}

function remplacer(contenu, ancien, nouveau, tous) {
  if (typeof ancien !== "string" || typeof nouveau !== "string" || ancien === "") return null;
  if (!contenu.includes(ancien)) return null;
  return tous ? contenu.split(ancien).join(nouveau) : contenu.replace(ancien, () => nouveau);
}

// Contenu du fichier après l'outil, ou null si on ne sait pas le calculer.
function contenuApres(outil, params, actuel) {
  if (outil === "Write") return typeof params.content === "string" ? params.content : null;
  if (outil === "Edit") return remplacer(actuel, params.old_string, params.new_string, params.replace_all);
  if (outil === "MultiEdit") {
    let contenu = actuel;
    for (const e of params.edits || []) {
      contenu = remplacer(contenu, e.old_string, e.new_string, e.replace_all);
      if (contenu === null) return null;
    }
    return contenu;
  }
  return null;
}

function fichiersValides(racine) {
  const trouves = [];
  const parcourir = (dossier) => {
    let entrees;
    try { entrees = fs.readdirSync(dossier, { withFileTypes: true }); } catch { return; }
    for (const e of entrees) {
      if (e.name === ".git" || e.name === "target" || e.name === "node_modules") continue;
      const complet = path.join(dossier, e.name);
      if (e.isDirectory()) parcourir(complet);
      else if (estValide(complet)) trouves.push(path.relative(racine, complet).replace(/\\/g, "/"));
    }
  };
  parcourir(racine);
  return trouves;
}

let entree = "";
process.stdin.on("data", (c) => (entree += c));
process.stdin.on("end", () => {
  let donnees;
  try { donnees = JSON.parse(entree); } catch { process.exit(0); }
  const outil = donnees.tool_name;
  const params = donnees.tool_input || {};

  if (["Edit", "Write", "MultiEdit"].includes(outil)) {
    const fichier = params.file_path || "";
    if (estValide(fichier)) {
      const genre = nature(fichier);
      const actuel = lire(fichier);
      const apres = contenuApres(outil, params, actuel);
      if (apres === null || !estAjoutPur(genre, actuel, apres)) {
        const quoi = genre === "feature" ? "Scénarios validés et gelés" : "Liste de tests validée";
        const ajout = genre === "feature" ? "un ajout pur de scénarios" : "un ajout pur de tests";
        demander(`${quoi} : ${path.basename(fichier)}. Modification (autre qu'${ajout}) à approuver par l'utilisateur.`);
      }
    }
    process.exit(0);
  }

  if (outil === "Bash" || outil === "PowerShell") {
    const commande = params.command || "";
    if (CIBLE_SHELL.test(commande) && ECRITURE_SHELL.test(commande)) {
      const racine = process.env.CLAUDE_PROJECT_DIR || donnees.cwd || process.cwd();
      const proteges = fichiersValides(racine);
      if (proteges.length > 0) {
        demander(`Commande touchant des scénarios ou des listes de tests alors que des fichiers sont validés et protégés (${proteges.join(", ")}). À approuver par l'utilisateur.`);
      }
    }
  }
  process.exit(0);
});
