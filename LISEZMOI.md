# SUZY – Appli pour harmonie

Application Android de l'Harmonie municipale de Beuvry-la-Forêt.
Elle affiche le site **harmoniebeuvry.blog** en plein écran, comme une vraie appli.

## Fonctionnement

1. **Démarrage** : logo SUZY au centre d'un fond noir (environ 2 secondes, ou jusqu'à ce que la page soit prête).
2. **Connexion d'abord** : au premier lancement, l'appli ouvre la page
   <https://harmoniebeuvry.blog/connexion-suzy/>. On s'y connecte avec **les mêmes identifiants que sur le site**.
   - « Se souvenir de moi » est coché automatiquement : on reste connecté d'un lancement à l'autre.
   - Sans connexion, seules les pages de connexion, d'inscription, de mot de passe oublié, d'aide et de données personnelles sont accessibles.
   - Après une déconnexion, l'appli revient à la page de connexion.
3. **Ensuite** : le site s'affiche normalement, avec les espaces membres.
   - Les liens extérieurs (HelloAsso, YouTube, Facebook, e-mail, téléphone…) s'ouvrent dans l'appli adaptée du téléphone.
   - Les partitions et documents se téléchargent dans le dossier « Téléchargements ».
   - Bouton Retour du téléphone = page précédente. Tirer vers le bas en haut de page = actualiser.
   - Sans Internet : écran « Pas de connexion Internet » avec un bouton « Réessayer ».

## Ouvrir et compiler le projet

1. Installer **Android Studio** (gratuit) : <https://developer.android.com/studio>
2. *File > Open* → choisir le dossier **SUZY**. Android Studio télécharge ce qu'il faut (quelques minutes la première fois).
3. Brancher un téléphone Android (mode développeur activé) ou utiliser un émulateur, puis cliquer sur ▶ *Run*.

## Publier sur le Play Store

1. *Build > Generate Signed App Bundle / APK* → **Android App Bundle** → créer une clé de signature
   (⚠️ garder précieusement le fichier de clé et son mot de passe : ils seront nécessaires pour chaque mise à jour).
2. Compte développeur Google Play (frais unique de 25 $) : <https://play.google.com/console>
3. Créer l'application :
   - **Titre sur le Play Store : « Appli pour harmonie »**
   - Nom sous l'icône du téléphone : « SUZY » (modifiable dans `app/src/main/res/values/strings.xml`).
   - Icône Play Store : `icone-play-store-512.png` (fournie à part).
4. Envoyer le fichier `.aab`, remplir la fiche (description, captures d'écran, politique de confidentialité :
   <https://harmoniebeuvry.blog/donnees-personnelles-cookies/>), puis lancer un test interne avant la publication.

## Réglages utiles (fichier `MainActivity.kt`)

- `DUREE_LOGO_MS` : durée minimale du logo au démarrage (2000 = 2 secondes).
- `PAGE_CONNEXION` : page de connexion ouverte au premier lancement.
- `PAGES_LIBRES` : pages visibles sans être connecté.

Pour chaque nouvelle version publiée, augmenter `versionCode` (1, 2, 3…) et `versionName` dans `app/build.gradle.kts`.

## Version iPhone (PWA)

Le dossier **`docs/`** contient SUZY en version web installable pour iPhone (mêmes écrans que l'appli Android).

**Mise en ligne (une seule fois)** : sur GitHub, *Settings > Pages* → *Source : Deploy from a branch* →
choisir la branche **`version-iphone`** (ou `main` une fois fusionnée) et le dossier **`/docs`** → *Save*.
Adresse obtenue : <https://vandeville353.github.io/SUZY/>

**Installation sur l'iPhone** : ouvrir l'adresse dans **Safari** → bouton *Partager* → **« Sur l'écran d'accueil »**.
SUZY apparaît alors avec son icône et s'ouvre en plein écran, comme une appli.

**Mise à jour** : quand `app/src/main/assets/suzy/index.html` change, reporter les changements dans `docs/index.html`
et augmenter `VERSION` dans `docs/sw.js` (par exemple `suzy-v2`).
