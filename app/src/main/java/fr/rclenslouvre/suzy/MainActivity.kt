package fr.rclenslouvre.suzy

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * SUZY – version Rotary Club Lens Louvre.
 *
 * L'appli a SES PROPRES écrans (elle n'affiche pas le site) :
 * connexion, fiche du membre, puis menu Trombinoscope / Assiduité / Calendrier / Club contact.
 * Ces écrans sont dans app/src/main/assets/suzy/index.html.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        const val ECRANS = "file:///android_asset/suzy/index.html"
        const val DUREE_LOGO_MS = 2_000L
    }

    private lateinit var web: WebView
    private var choixFichier: ValueCallback<Array<Uri>>? = null

    private val selecteurFichier =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultat ->
            choixFichier?.onReceiveValue(
                WebChromeClient.FileChooserParams.parseResult(resultat.resultCode, resultat.data)
            )
            choixFichier = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        val demarrage = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Roue Rotary sur fond bleu pendant 2 secondes au démarrage.
        val finLogo = SystemClock.uptimeMillis() + DUREE_LOGO_MS
        demarrage.setKeepOnScreenCondition { SystemClock.uptimeMillis() < finLogo }

        setContentView(R.layout.activity_main)
        web = findViewById(R.id.web)
        findViewById<SwipeRefreshLayout>(R.id.rafraichir).isEnabled = false
        findViewById<ProgressBar>(R.id.chargement).visibility = View.GONE
        findViewById<View>(R.id.hors_ligne).visibility = View.GONE

        web.setBackgroundColor(0xFF0F2F63.toInt())
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            builtInZoomControls = false
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, requete: WebResourceRequest): Boolean {
                val url = requete.url.toString()
                if (url.startsWith("file:///android_asset/")) return false
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (e: ActivityNotFoundException) { }
                return true
            }
        }

        // Choix de la photo du membre (galerie ou appareil photo).
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView,
                rappel: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                choixFichier?.onReceiveValue(null)
                choixFichier = rappel
                return try {
                    selecteurFichier.launch(params.createIntent()); true
                } catch (e: ActivityNotFoundException) {
                    choixFichier = null; false
                }
            }
        }

        // Bouton retour du téléphone : revient à l'écran précédent de SUZY.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.suzyBack && window.suzyBack()") { r ->
                    if (r != "true") finish()
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState) else web.loadUrl(ECRANS)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }
}
