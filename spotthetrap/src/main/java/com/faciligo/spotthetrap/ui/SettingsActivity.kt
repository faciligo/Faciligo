package com.faciligo.spotthetrap.ui

import com.faciligo.commun.ui.afficherBordABord
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.isVisible
import com.faciligo.spotthetrap.App
import com.faciligo.spotthetrap.BuildConfig
import com.faciligo.spotthetrap.R
import com.faciligo.spotthetrap.data.prefs.Prefs
import com.faciligo.spotthetrap.databinding.ActivitySettingsBinding
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val app get() = application as App

    /** Première entrée = langue du téléphone (étiquette vide), puis les langues proposées. */
    private val etiquettes: List<String> = listOf("") + Prefs.LANGUES

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        afficherBordABord(binding.root)

        val prefs = app.prefs
        binding.texteVersion.text = getString(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)

        // Langue du résultat : écrite directement par l'IA, sans traduction de notre part.
        val noms = etiquettes.map { nomLangue(it) }
        binding.champLangue.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, noms))
        binding.champLangue.setText(nomLangue(prefs.langue), false)

        // Langue de l'interface : seulement là où l'appli est réellement traduite.
        val nomsInterface = INTERFACE.map { nomLangue(it) }
        binding.champLangueInterface.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, nomsInterface)
        )
        val interfaceActuelle = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()
        binding.champLangueInterface.setText(nomLangue(interfaceActuelle), false)

        binding.btnEnregistrer.setOnClickListener {
            prefs.langue = etiquettes.getOrElse(noms.indexOf(binding.champLangue.text.toString())) { "" }
            Toast.makeText(this, R.string.reglages_enregistre, Toast.LENGTH_SHORT).show()

            // Recrée l'activité, donc à faire en dernier.
            val choisie = INTERFACE.getOrElse(nomsInterface.indexOf(binding.champLangueInterface.text.toString())) { "" }
            if (choisie != interfaceActuelle) {
                AppCompatDelegate.setApplicationLocales(
                    if (choisie.isBlank()) LocaleListCompat.getEmptyLocaleList()
                    else LocaleListCompat.forLanguageTags(choisie)
                )
            }
        }

        binding.btnVider.setOnClickListener {
            app.prefs.derniereLangueTexte = ""
            Toast.makeText(this, R.string.reglages_vide, Toast.LENGTH_SHORT).show()
        }

        // Exigé par Google (AdMob/RGPD) : un point d'accès pour revoir son consentement,
        // affiché seulement quand UserMessagingPlatform juge que ça s'applique.
        if (app.consentement.optionsVisibles(this)) {
            binding.btnConfidentialitePub.isVisible = true
            binding.btnConfidentialitePub.setOnClickListener {
                app.consentement.montrerOptions(this)
            }
        }

    }

    /** Nom de la langue écrit dans cette langue même (« Deutsch », « العربية »). */
    private fun nomLangue(etiquette: String): String {
        if (etiquette.isBlank()) {
            val systeme = Locale.getDefault()
            return getString(R.string.reglages_langue_systeme, systeme.getDisplayLanguage(systeme))
        }
        val locale = Locale.forLanguageTag(etiquette)
        return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }

    private companion object {
        /** Doit rester aligné sur res/xml/locale_config.xml et les dossiers values-xx/. */
        val INTERFACE = listOf("", "en", "fr")
    }
}
