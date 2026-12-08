package com.faciligo.commun.ui

import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Affichage bord à bord, imposé par Android 15 (demande du Play Store, v0.37). Remplace
 * `fitsSystemWindows`, obsolète : la page se décale elle-même sous la barre d'état, au-dessus
 * de la barre de navigation et du clavier.
 */
fun AppCompatActivity.afficherBordABord(racine: View) {
    enableEdgeToEdge()
    val gauche = racine.paddingLeft
    val haut = racine.paddingTop
    val droite = racine.paddingRight
    val bas = racine.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(racine) { v, insets ->
        val barres = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val clavier = insets.getInsets(WindowInsetsCompat.Type.ime())
        v.setPadding(gauche + barres.left, haut + barres.top, droite + barres.right, bas + maxOf(barres.bottom, clavier.bottom))
        WindowInsetsCompat.CONSUMED
    }
}
