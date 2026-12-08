package com.faciligo.commun.ui

import android.annotation.SuppressLint
import android.widget.EditText

/**
 * Champ à hauteur plafonnée dans une page qui défile : le texte du champ défile seul.
 * Sans ça, la page prend le geste et le texte du champ ne bouge pas. Un long texte collé
 * repoussait le bouton principal tout en bas (DecodeMe v0.36).
 */
@SuppressLint("ClickableViewAccessibility")
fun EditText.defilerDansLeChamp() {
    setOnTouchListener { v, _ ->
        if (v.canScrollVertically(1) || v.canScrollVertically(-1)) {
            v.parent.requestDisallowInterceptTouchEvent(true)
        }
        false
    }
}
