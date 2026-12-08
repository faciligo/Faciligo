# Faciligo

Deux applis Android qui rendent les documents compliqués plus faciles à comprendre. Elles partagent un même module, `commun`.

| Appli | En une phrase |
|---|---|
| **[DecodeMe](decodeme)** | Un courrier compliqué ? DecodeMe te l'explique en mots simples. |
| **[SpotTheTrap](spotthetrap)** | Repère les frais et pièges cachés d'un contrat, avant de signer. |

<p>
  <img src="decodeme/store/presentation-fr.png" width="45%" alt="DecodeMe">
  <img src="spotthetrap/store/presentation-fr.png" width="45%" alt="SpotTheTrap">
</p>

## DecodeMe

Vous photographiez ou partagez un courrier (administration, banque, assurance…). DecodeMe le résume en mots simples : de quoi il s'agit, ce qu'il faut faire, et avant quand.

<img src="decodeme/store/example-en-1.jpg" width="30%" alt="Exemple DecodeMe"> <img src="decodeme/store/setting-fr.jpg" width="30%" alt="Réglages DecodeMe">

## SpotTheTrap

Vous photographiez un contrat (bail, abonnement…). SpotTheTrap repère les clauses à surveiller : frais cachés, engagement, reconduction tacite…

<img src="spotthetrap/store/captures/result1.jpg" width="30%" alt="Résultat SpotTheTrap"> <img src="spotthetrap/store/captures/bail.jpg" width="30%" alt="Bail analysé">

## Comment les applis ont été construites

- **Structure** : un seul build Gradle avec trois modules : `commun` (client Gemini, outils partagés), `decodeme` et `spotthetrap`.
- **Langage** : Kotlin, vues XML.
- **IA** : API Gemini (`gemini-3.5-flash-lite`), appelée depuis le module `commun`.
- **Modèle économique** : gratuit, avec publicité AdMob et consentement RGPD (UMP).
- **Développement assisté par IA** : le code a été écrit avec [Claude Code](https://claude.com/claude-code).
- **Ce qui a marché** : mettre le client IA en commun a permis de créer la deuxième appli beaucoup plus vite.
- **Ce qui a été plus difficile** : extraire une réponse structurée et fiable du modèle. C'est le rôle de l'extracteur dans SpotTheTrap, qui est couvert par des tests.

## Lancer le projet

Pas besoin d'Android Studio : la compilation se fait dans Docker.

```powershell
.\build.ps1
```

Il faut une clé Gemini dans `decodeme/local.properties` et dans `spotthetrap/local.properties` :

```properties
GEMINI_API_KEY=votre_clé
```

Les clés de signature ne sont pas incluses dans ce dépôt.

## Licence

[MIT](LICENSE)
