package com.faciligo.commun.pub

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Consentement publicitaire (RGPD), obligatoire avant de demander la moindre publicité
 * à un utilisateur de l'Espace économique européen. Sans ce formulaire, l'appli
 * enfreindrait à la fois la politique AdMob et le RGPD — l'appli affichait déjà des
 * pubs sans lui, ce qui était une erreur.
 *
 * `canRequestAds()` renvoie toujours faux avant le premier appel à [demander] : rien
 * côté publicité (ni `MobileAds.initialize`, ni le moindre `loadAd`) ne doit s'exécuter
 * avant ça.
 */
class Consentement(private val journaliser: (String) -> Unit) {

    /**
     * À appeler une fois par lancement, depuis l'écran d'accueil (la seule Activity
     * disponible dès le départ). Affiche le formulaire seulement si l'utilisateur en a
     * besoin (EEA notamment) — [UserMessagingPlatform] décide seul de cette nécessité.
     * [pret] reçoit le résultat, qu'il y ait eu un formulaire ou non.
     */
    fun demander(activity: Activity, debug: Boolean = false, pret: (Boolean) -> Unit) {
        val infos = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().apply {
            if (debug) {
                // Force la géographie EEA en debug pour pouvoir tester le formulaire
                // depuis n'importe où : sans ça, impossible de le voir hors Europe.
                setConsentDebugSettings(
                    ConsentDebugSettings.Builder(activity)
                        .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                        .build()
                )
            }
        }.build()

        infos.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { erreur ->
                    if (erreur != null) journaliser("formulaire de consentement : ${erreur.message}")
                    pret(infos.canRequestAds())
                }
            },
            { erreur ->
                journaliser("consentement : mise à jour impossible : ${erreur.message}")
                pret(infos.canRequestAds())
            },
        )
    }

    /** Vrai sans re-déclencher le formulaire : à vérifier avant chaque chargement de pub. */
    fun pret(context: Context): Boolean = UserMessagingPlatform.getConsentInformation(context).canRequestAds()

    /** Google exige un point d'accès visible pour revoir ses choix — voir Réglages. */
    fun optionsVisibles(context: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun montrerOptions(activity: Activity, termine: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { erreur ->
            if (erreur != null) journaliser("options de confidentialité : ${erreur.message}")
            termine()
        }
    }
}
