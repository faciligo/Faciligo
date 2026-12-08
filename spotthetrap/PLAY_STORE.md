# Publication de SpotTheTrap sur le Play Store

État au 12 octobre 2026. Gratuit, avec publicité AdMob. Pas d'achat dans l'appli.

## 1. Prêt
- **Bundle** : `out/SpotTheTrap-0.8-release.aab` (versionCode 8). Le Play Store n'accepte plus les APK.
- **Clé d'envoi** : `keystore/spotthetrap-upload.jks` (RSA 4096, 30 ans) + mot de passe dans `keystore.properties`.
  Empreinte SHA-256 :
  `6E:B8:D5:C2:69:89:DF:45:6A:A6:53:AD:2F:2D:34:70:DC:C3:CA:48:91:D1:7E:F4:B3:CF:08:00:B9:44:B4:7F`
  **Ces deux fichiers ne sont dans aucun dépôt. Sauvegarde-les ailleurs (clé USB + gestionnaire de mots de passe).**
- **AdMob** : vrais identifiants en place ; consentement RGPD avant toute pub.
- **Icône 512 × 512** : `store/icone-512.png`.
- **Politique de confidentialité** : `store/github-pages/index.html` → https://faciligo.github.io/spotthetrap/
  (une fois déposée dans `faciligo/spotthetrap` et GitHub Pages activé : Settings → Pages → `main`, `/ (root)`).

## 2. Créer l'appli
Play Console → **Créer une appli** : nom **SpotTheTrap**, langue par défaut **Français (France)**,
**Appli**, **Gratuite**. Coche les deux déclarations (règles du programme, lois d'export des États-Unis).

## 3. Contenu de l'appli (Règles et programmes → Contenu de l'appli)
- **Politique de confidentialité** : `https://faciligo.github.io/spotthetrap/`
- **Annonces** : Oui, mon appli contient des annonces.
- **Accès à l'appli** : Toutes les fonctionnalités sont disponibles sans restriction (pas de compte).
- **Classification du contenu** : e-mail faciligo.academy@gmail.com, catégorie « Toutes les autres
  catégories d'applications » (utilitaire / productivité). Réponds **Non** à tout (violence, sexualité,
  langage, drogues, jeux d'argent). Pas d'interaction entre utilisateurs, pas de partage de position,
  pas d'achat de biens numériques.
- **Public cible** : **18 ans et plus** seulement (évite les règles « Familles »).
- **Identifiant publicitaire** : Oui → **Publicité**, **Analyse**, **Prévention des fraudes, sécurité et conformité**.
- **Appli gouvernementale** : Non. **Fonctionnalités financières** : Aucune. **Santé** : Non.
- **Actualités** : Non. **Suivi des contacts COVID** : Non.
- **Service de premier plan** : si la console le demande, la permission vient d'une bibliothèque
  Google (WorkManager) et l'appli ne s'en sert pas. Si la console bloque, je retire la permission.

## 4. Sécurité des données
- L'appli collecte ou partage des données : **Oui** (le texte envoyé à Gemini, et la publicité AdMob).
- Chiffrées pendant le transfert : **Oui** (HTTPS).
- Moyen de demander la suppression : tout est sur le téléphone, désinstaller efface tout
  (réponds selon ce que la console propose ; aucun compte n'existe).

| Type de données | Collectée / Partagée | Pourquoi | Facultatif ? | Traitement éphémère ? |
|---|---|---|---|---|
| **Identifiants de l'appareil → Identifiant publicitaire** | Collecté et partagé (AdMob) | Publicité, analyse, prévention des fraudes | Non (mais consentement RGPD) | Non |
| **Infos sur l'appli et performances → Diagnostics, plantages** | Collecté (AdMob) | Publicité, analyse | Non | Non |
| **Messages → Autres messages dans l'appli** (le texte du contrat) | Collecté et partagé (Google Gemini, sous-traitant), non gardé par l'appli | Fonctionnement de l'appli | Non (sans envoi, pas d'analyse) | **Oui** |

Le **texte** du contrat part chez Google Gemini quand la personne appuie sur le bouton, après accord
(une boîte de dialogue au premier envoi) et après masquage sur le téléphone (IBAN, e-mail, téléphone,
numéros longs). L'appli ne le garde pas. Choisis le type de donnée qui colle le mieux dans la console
(« Autres messages dans l'appli », ou « Autres contenus générés par l'utilisateur »). Les **fichiers**
et les **photos** ne sont jamais envoyés (lus sur le téléphone) : ne les déclare pas. Les noms ou
adresses écrits en clair dans le texte peuvent partir : la politique de confidentialité le dit.

## 5. Fiche du Store (Croissance → Fiche Play Store principale)

Catégorie : **Productivité**. E-mail de contact : **faciligo.academy@gmail.com** (affiché publiquement).

### Français
- Titre (30 max) :
  ```
  SpotTheTrap : clauses cachées
  ```
- Description courte (80 max) :
  ```
  Repère les frais et pièges cachés d'un contrat, avant de signer.
  ```
- Description complète (4 000 max) :
  ```
  Personne ne lit les conditions générales. Pourtant, c'est là que se cachent les engagements de 24 mois, les frais d'annulation et le partage de tes données. SpotTheTrap les lit pour toi, avant que tu signes ou que tu coches « J'accepte ».

  📄 Charge le document (PDF, Word, image), prends-le en photo, ou colle son texte : CGU, bail, devis, abonnement téléphone, salle de sport, box internet, assurance…

  ⚠️ SpotTheTrap ne te montre que ce qui pose problème :
  • 🔁 Engagement et renouvellement : durée minimum, reconduction automatique, préavis long, essai gratuit qui devient payant
  • 💸 Frais et pénalités : frais d'annulation, pénalités de retard, prix qui peut augmenter sans te demander
  • 🕵️ Données personnelles : données revendues ou partagées, publicité, accès à ta position ou à tes contacts
  • ⚠️ Autres pièges : réparations à ta charge, droits auxquels tu renonces

  Pour chaque point, tu vois la phrase exacte du contrat, et ce qu'elle veut dire en mots simples. Exemple : « reconduit tacitement par périodes de douze mois » devient « Si tu oublies d'arrêter, le contrat repart pour un an de plus, et tu continues à payer. »

  ✅ Anti-invention : l'appli vérifie que chaque phrase citée est vraiment dans ton texte, et te prévient sinon.

  🔒 Tes infos restent à toi
  • Le document ou la photo est lu sur ton téléphone. Le fichier n'est jamais envoyé.
  • Pour l'analyser, seul le texte est envoyé à l'IA Google Gemini, après avoir caché tes infos personnelles (compte bancaire, mail, téléphone, numéros).
  • SpotTheTrap ne garde pas ton texte.
  • Pas de compte, pas d'inscription.

  Gratuit, grâce à la publicité.

  SpotTheTrap t'aide à repérer les pièges, mais il peut en rater ou se tromper. Ce n'est pas un avis juridique.
  ```

### English (Gérer les traductions → Anglais)
- Title (30 max):
  ```
  SpotTheTrap: hidden clauses
  ```
- Short description (80 max):
  ```
  Spot hidden fees and lock-ins in any contract, before you sign.
  ```
- Full description (4,000 max):
  ```
  Nobody reads the terms and conditions. Yet that is where 24-month lock-ins, cancellation fees and data sharing hide. SpotTheTrap reads them for you, before you sign or tick "I accept".

  📄 Load the document (PDF, Word, image), take a photo, or paste the text: terms and conditions, lease, quote, phone plan, gym, internet box, insurance…

  ⚠️ SpotTheTrap only shows you what is a problem:
  • 🔁 Commitment and automatic renewal: minimum period, auto-renewal, long notice, free trial that turns into a paid plan
  • 💸 Fees and penalties: cancellation fees, late fees, prices that can go up without asking you
  • 🕵️ Your personal data: data sold or shared, advertising, access to your location or contacts
  • ⚠️ Other traps: repairs you must pay for, rights you give up

  For each point, you see the exact sentence of the contract, and what it means in plain words. Example: "renewed tacitly for successive twelve-month periods" becomes "If you forget to cancel, the contract starts again for one more year, and you keep paying."

  ✅ No made-up quotes: the app checks that each quoted sentence is really in your text, and warns you if not.

  🔒 Your details stay yours
  • The document or photo is read on your phone. The file is never sent.
  • To check it, only the text is sent to the Google Gemini AI, after your personal details (bank account, email, phone, ID numbers) are hidden.
  • SpotTheTrap does not keep your text.
  • No account, no sign-up.

  Free, thanks to ads.

  SpotTheTrap helps you spot traps, but it can miss some or get it wrong. It is not legal advice.
  ```

### Notes de version 0.8 (texte prêt à coller)
Les versions 0.6 et 0.7 (IA sur le téléphone) n'ont pas été publiées.

Français (500 max) :
```
• Plus rien à télécharger : l'IA marche en ligne, avec Google Gemini. Plus rapide, et sur tous les téléphones.
• Tes infos personnelles sont cachées avant l'envoi. SpotTheTrap ne garde pas ton texte.
• Si tu avais téléchargé l'IA (762 Mo), la place est rendue toute seule.
```

English (500 max):
```
• Nothing to download any more: the AI works online, with Google Gemini. Faster, and on every phone.
• Your personal details are hidden before sending. SpotTheTrap does not keep your text.
• If you had downloaded the AI (762 MB), the space is freed automatically.
```

## 6. Visuels
- Icône 512 × 512 : `store/icone-512.png`.
- Image de présentation 1024 × 500 : `store/presentation-fr.png` et `store/presentation-en.png` (sources SVG à côté).
- Au moins **2 captures d'écran** du téléphone (4 conseillées) : l'accueil avec les 3 boutons ; un
  résultat avec plusieurs pièges ; l'attente avec le pourcentage ; les réglages.
  **Utilise un faux contrat, jamais un vrai avec ton nom.**

## 7. Test fermé puis production
*Tester → Test fermé → Créer un canal* : envoie `out/SpotTheTrap-0.8-release.aab`, ajoute au moins
12 testeurs (liste d'e-mails ou groupe Google — les testeurs de DecodeMe peuvent resservir), publie.
Au premier envoi, garde la **signature d'application par Google Play** (proposée par défaut).
Les testeurs acceptent l'invitation et gardent l'appli **14 jours d'affilée**. Ensuite :
*Demander l'accès à la production* (réponse en ~7 jours).

## 8. Après
- AdMob → Applis → SpotTheTrap → relier à la fiche Play Store une fois créée.
- Tous les téléphones à nouveau (32 et 64 bits). **Internet obligatoire** pour analyser un texte.
- **Clé Gemini** : celle de SpotTheTrap (local.properties). Surveille le quota et la facturation dans
  Google AI Studio : avec le palier gratuit, Google peut se servir des textes envoyés pour améliorer
  ses produits ; avec un compte payant, non. À vérifier avant la publication.
- À chaque version, j'augmente `versionCode` : le Play Store refuse deux fois le même numéro.
