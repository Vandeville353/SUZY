# SUZY – version Rotary Club Lens Louvre

Appli Android des membres du Rotary Club Lens Louvre (moteur SUZY).
Nom sous l'icône : « RC Lens Louvre ». Identifiant Android : `fr.rclenslouvre.suzy`
(différent de l'appli de l'harmonie : les deux peuvent être installées sur le même téléphone).

## Deux applis
- **RC Lens Louvre** (`fr.rclenslouvre.suzy`) : version standard.
- **RC Lens Plus** (`fr.rclenslouvre.suzy.plus`) : en plus, les rubriques Rotary Lens Louvre (président, devise, comité), Rotary district et Rotary monde, réglables dans Paramètres.
Même code pour les deux (variantes Gradle `standard` et `plus`, différence dans `edition.js`).

## Fonctionnement
1. Démarrage : roue Rotary et « RC Lens Louvre » sur fond bleu (2 secondes).
2. Connexion : identifiant `ll`, mot de passe donné par le président du club.
3. Première fois : le membre crée sa fiche (photo, nom, fonction, téléphone, e-mail, quelques mots).
4. Menu : Trombinoscope · Assiduité · Calendrier · Club contact.

## À compléter (fichier `app/src/main/assets/suzy/index.html`, partie « RÉGLAGES DU CLUB »)
- `MOT_DE_PASSE` : le mot de passe du club (vide = tout mot de passe accepté).
- `LIEU`, `EMAIL_CLUB` : lieu des réunions, adresse e-mail du club.
- `BUREAU` : président, secrétaire, trésorier… (nom, fonction, téléphone, e-mail).
- `MEMBRES` : les membres du trombinoscope.
- `CALENDRIER` : réunions, actions et soirées (date au format AAAA-MM-JJ).

## Fabriquer l'APK (GitHub)
Chaque envoi sur la branche `main` lance la fabrication (onglet **Actions** › « Fabriquer l'APK de SUZY Rotary »).
À la fin, l'APK se télécharge dans **Artifacts › SUZY-Rotary-apk**. On peut aussi relancer avec **Run workflow**.

Icône Play Store : `icone-play-store-512.png`.
Pour chaque nouvelle version, augmenter `versionCode` et `versionName` dans `app/build.gradle.kts`.
