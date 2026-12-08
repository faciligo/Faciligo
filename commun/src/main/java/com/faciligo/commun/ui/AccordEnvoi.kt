package com.faciligo.commun.ui

import android.app.Activity
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Avant le tout premier envoi à Gemini, on dit simplement où part le texte, et la
 * personne choisit. Sa réponse « Accepter » est retenue par l'appli ([accepter]) : la
 * boîte ne revient plus ensuite. « Annuler » n'envoie rien.
 */
object AccordEnvoi {

    fun demander(
        activite: Activity,
        dejaDonne: Boolean,
        @StringRes titre: Int,
        @StringRes message: Int,
        @StringRes boutonAccepter: Int,
        @StringRes boutonAnnuler: Int,
        accepter: () -> Unit,
        suite: () -> Unit,
    ) {
        if (dejaDonne) {
            suite()
            return
        }
        MaterialAlertDialogBuilder(activite)
            .setTitle(titre)
            .setMessage(message)
            .setPositiveButton(boutonAccepter) { _, _ ->
                accepter()
                suite()
            }
            .setNegativeButton(boutonAnnuler, null)
            .show()
    }
}
