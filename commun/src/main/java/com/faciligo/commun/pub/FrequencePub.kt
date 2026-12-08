package com.faciligo.commun.pub

/**
 * Pub plein écran : au plus une toutes les [intervalleMs] (3 min par défaut). Sans plafond,
 * quelqu'un qui enchaîne plusieurs courriers en verrait une à chaque fois : pénible pour lui,
 * et mal vu par AdMob. Gardé en mémoire : relancer l'appli remet le compteur à zéro, c'est
 * voulu (la première pub d'une nouvelle visite reste possible).
 */
class FrequencePub(
    private val intervalleMs: Long = 3 * 60_000L,
    private val horloge: () -> Long = System::currentTimeMillis,
) {
    private var derniere: Long? = null

    fun autorisee(): Boolean {
        val d = derniere ?: return true
        return horloge() - d >= intervalleMs
    }

    /** À appeler quand la pub va vraiment s'afficher. */
    fun affichee() {
        derniere = horloge()
    }
}
