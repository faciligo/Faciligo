# Publication de DecodeMe sur le Play Store

État au 12 octobre 2026. Ce qui est **fait** est dans le code. Ce qui est **à faire**
demande un compte ou une décision de ta part.

**Modèle** : gratuit, avec publicité AdMob. Pas d'achat dans l'appli.

---

## 1. Ce qui est prêt

- **Bundle à envoyer** : `out/DecodeMe-0.43-release.aab` (versionCode 43). Le
  Play Store n'accepte plus les APK.
- **Clé d'envoi** : `keystore/decodeme-upload.jks`, RSA 4096, valable 30 ans. Son mot de passe
  aléatoire est dans `keystore.properties`.
  Empreinte SHA-256 :
  `B3:3C:A9:30:62:9C:58:9B:14:ED:40:11:9C:31:E1:64:D1:41:DE:40:A5:D7:E2:B7:01:C2:21:C9:D9:07:4E:FD`
  **Ces deux fichiers sont exclus du dépôt (.gitignore). Sauvegarde-les ailleurs, par exemple
  sur une clé USB et dans un gestionnaire de mots de passe. Sans eux, plus aucune mise à jour
  n'est possible.** (Si tu actives la « signature d'application par Google Play », ce qui est
  proposé par défaut, Google peut réinitialiser une clé d'envoi perdue, mais c'est long.)
- **Vrais IDs AdMob** en place. Le consentement RGPD (UMP) s'affiche avant toute publicité.
- **Politique de confidentialité** : `CONFIDENTIALITE.md` et `confidentialite.html`, prête à
  héberger. **Contact : faciligo.academy@gmail.com.**

## 2. À faire, dans l'ordre

### a. Compte développeur Play (le plus long, à lancer en premier)
Inscription sur https://play.google.com/console, 25 $ US une seule fois, avec vérification
d'identité (quelques jours). Tu as peut-être déjà ce compte pour ExplainMe : un seul compte
suffit pour toutes tes applis.

**Compte personnel** : Google impose un **test fermé avec au moins 12 testeurs pendant 14
jours d'affilée** avant d'ouvrir l'accès à la production. Il faut donc publier d'abord en test fermé.

### b. Héberger la politique de confidentialité
**Fait (29/09/2026)** : https://faciligo.github.io/decodeme/ (dépôt public `faciligo/decodeme`, GitHub Pages).
À chaque modification de `confidentialite.html`, redéposer le fichier (sous les noms `index.html` et `confidentialite.html`).

### c. Relier AdMob à l'appli
Dans AdMob, sous Applis → DecodeMe → Paramètres de l'appli, relie l'appli à sa fiche Play Store
une fois celle-ci créée. Crée aussi le fichier **app-ads.txt** sur le site de développeur si tu
en as un (conseillé, pas obligatoire).

### d. Créer l'appli dans la Play Console
Réponses à donner :
- Nom : **DecodeMe**. Langue par défaut : français. Type : appli. Gratuite.
- **Contenu de l'appli** (menu *Règles et programmes → Contenu de l'appli*) :
  - Politique de confidentialité : `https://faciligo.github.io/decodeme/`
  - Annonces : **Oui, mon appli contient des annonces**.
  - Accès à l'appli : **Toutes les fonctionnalités sont disponibles sans restriction** (pas de compte).
  - Classification du contenu : catégorie « Utilitaire / Productivité ». Réponds **Non** à tout
    (violence, sexualité, jeux d'argent, etc.). Aucune interaction entre utilisateurs.
  - Public cible : **18 ans et plus** seulement. Cela évite les règles « Familles ».
  - Identifiant publicitaire : **Oui**, pour la **publicité** (AdMob l'ajoute).
  - Appli gouvernementale : Non. Appli financière : Non. Appli santé : Non.
  - Service de premier plan : si la console le demande, la permission vient d'une
    bibliothèque Google (WorkManager) et l'appli ne s'en sert pas. Si la console bloque sur
    ce point, dis-le-moi et je retirerai la permission.
- **Sécurité des données** :
  - L'appli collecte ou partage des données : **Oui** (le texte envoyé à Gemini, et la publicité AdMob).
  - Toutes les données sont-elles chiffrées pendant le transfert ? **Oui** (HTTPS).
  - Les utilisateurs peuvent-ils demander la suppression ? Tout est sur le téléphone, donc
    désinstaller efface tout. Réponds selon ce que propose la console.
  - Données déclarées :
    | Type | Collectée / Partagée | Pourquoi | Facultatif ? |
    |---|---|---|---|
    | *Identifiants de l'appareil → Identifiant publicitaire* | Collecté et partagé (AdMob) | Publicité | Non (mais consentement RGPD) |
    | *Infos sur l'appli et performances → Diagnostics* | Collecté (AdMob) | Publicité, analyse | Non |
    | *Messages → Autres messages dans l'appli* (le texte du courrier) | Collecté et partagé (Google Gemini, sous-traitant), **traité de façon éphémère**, non gardé par l'appli | Fonctionnement de l'appli | Non (sans envoi, pas d'explication) |
  - Le **texte** du courrier part chez Google Gemini quand la personne appuie sur « Expliquer »,
    après accord (une boîte de dialogue au premier envoi) et après masquage sur le téléphone
    (IBAN, e-mail, téléphone, numéros longs). L'appli ne le garde pas. Choisis le type de donnée
    qui colle le mieux dans la console (« Autres messages dans l'appli », ou « Autres contenus
    générés par l'utilisateur »), et coche « traité de façon éphémère ».
  - Les **fichiers** et les **photos** ne sont jamais envoyés (lus sur le téléphone) : ne les déclare pas.
  - Les noms ou adresses écrits en clair dans le texte peuvent partir : la politique de
    confidentialité le dit.

### e. Fiche du Store (texte prêt à coller)

Copie chaque bloc tel quel dans la Play Console (*Croissance → Fiche Play Store principale*,
puis *Gérer les traductions → Anglais* pour la version anglaise).

**Français**
- Titre (30 max) :
  ```
  DecodeMe : courriers expliqués
  ```
- Description courte (80 max) :
  ```
  Un courrier compliqué ? DecodeMe te l'explique en mots simples.
  ```
- Description complète (4 000 max) :
  ```
  « Mise en demeure », « majoration », « délai imparti »… Tu as reçu un courrier et tu ne sais pas ce qu'on attend de toi ? DecodeMe te l'explique en mots simples, en quelques secondes.

  📄 Charge le PDF ou le fichier Word, 📷 prends le courrier en photo, ou colle son texte.

  💡 Tu reçois une fiche claire :
  • En résumé : le message principal, en une phrase
  • Points clés : les 3 choses importantes à savoir
  • Action à faire : ce que tu dois faire, concrètement
  • Échéance : la date limite
  • Argent : la somme à payer ou à recevoir

  Exemple : une relance de paiement de 10 lignes devient « Tu dois payer 248,60 € avant le 15 octobre 2026, sinon ils ajouteront 10 % de frais. »

  🔒 Tes infos restent à toi
  • Le document ou la photo est lu sur ton téléphone. Le fichier n'est jamais envoyé.
  • Pour l'expliquer, seul le texte est envoyé à l'IA Google Gemini, après avoir caché tes infos personnelles (compte bancaire, mail, téléphone, numéros).
  • DecodeMe ne garde pas ton texte.
  • Pas de compte, pas d'inscription.

  🌍 Le courrier est dans une autre langue ? La fiche est écrite dans la tienne : français, anglais, espagnol, allemand, italien, portugais, roumain, turc, russe ou arabe.

  Pour qui ? Pour tous ceux que la paperasse fatigue ou inquiète : jeunes qui reçoivent leurs premiers courriers, personnes installées dans un nouveau pays, parents débordés…

  Gratuit, grâce à la publicité.

  DecodeMe t'aide à comprendre, mais ne remplace pas un conseil juridique. En cas de doute, contacte l'organisme qui t'a écrit.
  ```

**English (en-US / en-GB)**
- Title (30 max):
  ```
  DecodeMe: letters explained
  ```
- Short description (80 max):
  ```
  A confusing letter? DecodeMe explains it in simple words.
  ```
- Full description (4,000 max):
  ```
  "Formal notice", "late penalty", "outstanding amount"… Got a letter and not sure what they want from you? DecodeMe explains it in plain words, in seconds.

  📄 Load the PDF or Word file, 📷 take a photo of the letter, or paste its text.

  💡 You get a clear summary:
  • In short: the main message, in one sentence
  • Key points: the 3 things that matter
  • What to do: exactly what you need to do
  • Deadline: the date that counts
  • Money: the amount to pay or to receive

  Example: a 10-line payment reminder becomes "You must pay €248.60 before 15 October 2026, or they will add a 10% fee."

  🔒 Your details stay yours
  • The document or photo is read on your phone. The file is never sent.
  • To explain it, only the text is sent to the Google Gemini AI, after your personal details (bank account, email, phone, ID numbers) are hidden.
  • DecodeMe does not keep your text.
  • No account, no sign-up.

  🌍 Letter in another language? The summary is written in yours: English, French, Spanish, German, Italian, Portuguese, Romanian, Turkish, Russian or Arabic.

  Who is it for? Anyone who finds paperwork tiring or stressful: young people getting their first official letters, people who just moved to a new country, busy parents…

  Free, thanks to ads.

  DecodeMe helps you understand, but it is not legal advice. If in doubt, contact whoever sent you the letter.
  ```
- Feature graphic: `store/presentation-en.png`. Screenshots: take them with the app in English
  (Settings → Language of the app) and an English letter (`store/example-en-1.png`).

- Catégorie : **Productivité**. E-mail de contact : obligatoire, et affiché publiquement.

### f. Visuels
- Icône **512 × 512** : prête, `store/icone-512.png` (déjà intégrée dans l'appli).
- Image de présentation **1024 × 500** : prête, `store/presentation-fr.png` et `store/presentation-en.png`.
- Au moins **2 captures d'écran** du téléphone, 4 conseillées :
  1. l'accueil avec les boutons Photo / Coller ;
  2. une fiche complète (avec le badge « Lu en ligne par Google Gemini ») ;
  3. l'attente avec le pourcentage ;
  4. les réglages (langue de la fiche).
  **Utilise un faux courrier, jamais un vrai avec ton nom.**

### g. Test fermé
*Tester → Test fermé → Créer un canal*. Envoie `out/DecodeMe-0.43-release.aab`, ajoute les
e-mails des 12 testeurs ou plus (liste ou groupe Google), et publie. Les testeurs doivent
**accepter l'invitation** et **garder l'appli installée 14 jours**. Ensuite :
*Demander l'accès à la production*. Google pose quelques questions sur le test ; la réponse
arrive en environ 7 jours.

### h. Mises à jour
À chaque version, j'augmente `versionCode` et je refais le bundle. Le Play Store refuse
deux fois le même numéro.

### i. Notes de version 0.43 (texte prêt à coller)
Les versions 0.41 et 0.42 (IA sur le téléphone) n'ont pas été publiées.

Français (500 max) :
```
• Plus rien à télécharger : l'IA marche en ligne, avec Google Gemini. Plus rapide, et sur tous les téléphones.
• Tes infos personnelles sont cachées avant l'envoi. DecodeMe ne garde pas ton texte.
• Nouveau : charge un PDF ou un fichier Word.
• Si tu avais téléchargé l'IA (762 Mo), la place est rendue toute seule.
```

English (500 max):
```
• Nothing to download any more: the AI works online, with Google Gemini. Faster, and on every phone.
• Your personal details are hidden before sending. DecodeMe does not keep your text.
• New: load a PDF or Word file.
• If you had downloaded the AI (762 MB), the space is freed automatically.
```

## 3. Points d'attention
- **Tous les téléphones** à nouveau (32 et 64 bits) : plus de bibliothèque native d'IA.
- **Internet obligatoire** pour expliquer un courrier. Sans internet, l'appli le dit.
- **Clé Gemini** : celle de DecodeMe (local.properties). Surveille le quota et la facturation
  dans Google AI Studio : avec le palier gratuit, Google peut se servir des textes envoyés pour
  améliorer ses produits ; avec un compte payant, non. À vérifier avant la publication.
- **Écritures non latines** : la photo lit mal l'arabe et le russe pour l'instant (le texte
  collé marche). La description ne promet la photo que de façon générale : c'est acceptable,
  mais ce sera à améliorer.
