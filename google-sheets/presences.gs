/**
 * SUZY – RC Lens Louvre : présences aux réunions (Google Sheets)
 * À coller dans Extensions › Apps Script du tableau, puis Déployer › Nouveau déploiement › Application Web
 * (Exécuter en tant que : Moi · Qui a accès : Tout le monde).
 */
const CLE = 'zJlvahtqIFTwW5gb';   // même valeur que CLE_PRESENCES dans l'appli
// Code du rotarien désigné pour la rubrique « Paramètres » de l'appli.
// ⚠️ À CHANGER ici, dans votre copie du script (ne pas le publier sur GitHub).
const CODE_ADMIN = 'A_CHOISIR';
const ONGLET = 'Présences';
const ONGLET_CLUB = 'Club';
const REPONSES = ['Présent', 'Excusé', 'Absent'];

function doGet(e) {
  const p = e.parameter || {};
  if (p.cle !== CLE) return json({ ok: false, err: 'cle' });
  const sh = feuille();
  if (p.action === 'set') {
    const date = String(p.date || ''), nom = String(p.nom || '').trim().slice(0, 80), rep = String(p.rep || '');
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || !nom) return json({ ok: false, err: 'donnees' });
    const verrou = LockService.getScriptLock(); verrou.waitLock(10000);
    try {
      const v = sh.getDataRange().getValues();
      let ligne = -1;
      for (let i = 1; i < v.length; i++) if (txtDate(v[i][0]) === date && v[i][1] === nom) { ligne = i + 1; break; }
      if (!REPONSES.includes(rep)) { if (ligne > 0) sh.deleteRow(ligne); }
      else if (ligne > 0) sh.getRange(ligne, 3, 1, 2).setValues([[rep, new Date()]]);
      else sh.appendRow([date, nom, rep, new Date()]);
    } finally { verrou.releaseLock(); }
  }
  if (p.action === 'checkadmin') return json({ ok: true, admin: estAdmin(p.code), rows: lire(sh) });
  if (p.action === 'club') return json({ ok: true, club: lireClub(), rows: lire(sh) });
  return json({ ok: true, rows: lire(sh) });
}

// Enregistrement des paramètres du club (rubrique « Paramètres », réservée au rotarien désigné)
function doPost(e) {
  let p = {};
  try { p = JSON.parse(e.postData.contents); } catch (err) { return json({ ok: false, err: 'donnees' }); }
  if (p.cle !== CLE) return json({ ok: false, err: 'cle' });
  if (!estAdmin(p.code)) return json({ ok: false, err: 'code' });
  if (p.action !== 'setclub' || !p.club) return json({ ok: false, err: 'action' });
  const c = p.club, txt = (v, n) => String(v || '').trim().slice(0, n || 200);
  const liste = (l, cles) => (Array.isArray(l) ? l : []).slice(0, 300).map(r => {
    const o = {}; cles.forEach(k => { o[k] = txt(r && r[k]); }); return o; });
  const m = c.monde || {};
  const di = c.district || {}, cl = c.club || {};
  const club = {
    club: { president: txt(cl.president), annee: txt(cl.annee, 20), devise: txt(cl.devise, 300) },
    comite: liste(c.comite, ['nom', 'fonction']),
    district: { numero: txt(di.numero, 10), gouverneur: txt(di.gouverneur), devise: txt(di.devise, 300) },
    monde: { president: txt(m.president), annee: txt(m.annee, 20), convention_date: /^\d{4}-\d{2}-\d{2}$/.test(m.convention_date || '') ? m.convention_date : '', convention_lieu: txt(m.convention_lieu) },
    lieu: txt(c.lieu, 300), email: txt(c.email),
    bureau: liste(c.bureau, ['nom', 'fonction', 'tel', 'email']),
    membres: liste(c.membres, ['nom', 'fonction', 'photo']),
    calendrier: liste(c.calendrier, ['date', 'heure', 'titre', 'type', 'lieu']).filter(r => /^\d{4}-\d{2}-\d{2}$/.test(r.date))
  };
  const verrou = LockService.getScriptLock(); verrou.waitLock(10000);
  try { feuilleClub().getRange('A2').setValue(JSON.stringify(club)).setNote('Modifié le ' + new Date().toLocaleString('fr-FR')); }
  finally { verrou.releaseLock(); }
  return json({ ok: true, club: club });
}

function estAdmin(code) { return CODE_ADMIN !== 'A_CHOISIR' && String(code || '') === CODE_ADMIN; }
function feuilleClub() {
  const ss = SpreadsheetApp.getActive();
  let sh = ss.getSheetByName(ONGLET_CLUB);
  if (!sh) { sh = ss.insertSheet(ONGLET_CLUB); sh.getRange('A1').setValue('Paramètres du club (rempli par l\'appli, ne pas modifier à la main)'); }
  return sh;
}
function lireClub() {
  const v = feuilleClub().getRange('A2').getValue();
  try { return v ? JSON.parse(v) : null; } catch (err) { return null; }
}
function lire(sh) {
  return sh.getDataRange().getValues().slice(1).getValues().slice(1)
    .filter(r => r[0] && r[1])
    .map(r => ({ date: txtDate(r[0]), nom: String(r[1]), rep: String(r[2]) }));
}

function feuille() {
  const ss = SpreadsheetApp.getActive();
  let sh = ss.getSheetByName(ONGLET);
  if (!sh) sh = ss.insertSheet(ONGLET);
  if (sh.getLastRow() === 0) {
    sh.appendRow(['Réunion (date)', 'Membre', 'Réponse', 'Mis à jour le']);
    sh.getRange('A:A').setNumberFormat('@');
    sh.setFrozenRows(1);
  }
  return sh;
}
function txtDate(d) {
  return d instanceof Date ? Utilities.formatDate(d, Session.getScriptTimeZone(), 'yyyy-MM-dd') : String(d);
}
function json(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}
