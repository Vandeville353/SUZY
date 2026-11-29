package fr.harmoniebeuvry.suzy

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
 * SUZY – Logiciel pour harmonie.
 *
 * L'appli a SES PROPRES écrans (elle n'affiche pas le site) :
 * connexion, fiche du musicien, puis menu Trombinoscope / Agenda / 3e rubrique.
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

        // Logo SUZY sur fond noir pendant 2 secondes au démarrage.
        val finLogo = SystemClock.uptimeMillis() + DUREE_LOGO_MS
        demarrage.setKeepOnScreenCondition { SystemClock.uptimeMillis() < finLogo }

        setContentView(R.layout.activity_main)
        web = findViewById(R.id.web)
        findViewById<SwipeRefreshLayout>(R.id.rafraichir).isEnabled = false
        findViewById<ProgressBar>(R.id.chargement).visibility = View.GONE
        findViewById<View>(R.id.hors_ligne).visibility = View.GONE

        web.setBackgroundColor(0xFF0B0B0F.toInt())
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

        // Choix de la photo du musicien (galerie ou appareil photo).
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
package fr.harmoniebeuvry.suzy

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.view.View
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * SUZY – application de l'Harmonie municipale de Beuvry-la-Forêt.
 *
 * L'appli affiche le site harmoniebeuvry.blog. Au premier lancement (ou après
 * une déconnexion), elle ouvre d'abord la page de connexion du site : on s'y
 * connecte avec les MÊMES identifiants que sur le site. La connexion est
 * ensuite gardée d'un lancement à l'autre.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        const val SITE = "https://harmoniebeuvry.blog"
        const val HOTE = "harmoniebeuvry.blog"
        const val PAGE_CONNEXION = "$SITE/connexion-suzy/"
        const val PAGE_ACCUEIL = "$SITE/"

        /** Durée minimale d'affichage du logo au démarrage (millisecondes). */
        const val DUREE_LOGO_MS = 2_000L

        /** Pages consultables sans être connecté (connexion, inscription, mot de passe, aide). */
        val PAGES_LIBRES = listOf(
            "/connexion-suzy", "/login", "/register", "/inscription", "/password-reset", "/wp-login.php",
            "/aide", "/donnees-personnelles-cookies", "/logout"
        )
    }

    private lateinit var web: WebView
    private lateinit var rafraichir: SwipeRefreshLayout
    private lateinit var chargement: ProgressBar
    private lateinit var horsLigne: View

    private var premierePageChargee = false
    private var choixFichier: ValueCallback<Array<Uri>>? = null

    private val selecteurFichier =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultat ->
            choixFichier?.onReceiveValue(
                WebChromeClient.FileChooserParams.parseResult(resultat.resultCode, resultat.data)
            )
            choixFichier = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val demarrage = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Le logo reste affiché au moins DUREE_LOGO_MS, et jusqu'au chargement de la première page.
        val finLogo = SystemClock.uptimeMillis() + DUREE_LOGO_MS
        demarrage.setKeepOnScreenCondition {
            SystemClock.uptimeMillis() < finLogo || (!premierePageChargee && SystemClock.uptimeMillis() < finLogo + 6_000)
        }

        setContentView(R.layout.activity_main)
        web = findViewById(R.id.web)
        rafraichir = findViewById(R.id.rafraichir)
        chargement = findViewById(R.id.chargement)
        horsLigne = findViewById(R.id.hors_ligne)

        configurerWebView()

        rafraichir.setColorSchemeColors(0xFFFF2E4D.toInt(), 0xFF1FB6FF.toInt())
        rafraichir.setOnRefreshListener { web.reload() }
        // Le « tirer pour actualiser » ne se déclenche que si la page est tout en haut.
        rafraichir.setOnChildScrollUpCallback { _, _ -> web.scrollY > 0 }

        findViewById<Button>(R.id.reessayer).setOnClickListener { demarrer() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState)
            premierePageChargee = true
        } else {
            demarrer()
        }
    }

    /** Ouvre l'accueil si on est déjà connecté, sinon la page de connexion. */
    private fun demarrer() {
        if (!internetDisponible()) {
            afficherHorsLigne(true)
            premierePageChargee = true
            return
        }
        afficherHorsLigne(false)
        web.loadUrl(if (estConnecte()) PAGE_ACCUEIL else pageConnexion())
    }

    private fun pageConnexion(): String =
        PAGE_CONNEXION + "?redirect_to=" + Uri.encode(PAGE_ACCUEIL)

    /** WordPress pose le cookie « wordpress_logged_in_… » quand on est connecté. */
    private fun estConnecte(): Boolean =
        CookieManager.getInstance().getCookie(SITE)?.contains("wordpress_logged_in_") == true

    private fun estPageLibre(url: String): Boolean {
        val chemin = Uri.parse(url).path ?: "/"
        return PAGES_LIBRES.any { chemin.startsWith(it) }
    }

    private fun estDuSite(url: String): Boolean {
        val hote = Uri.parse(url).host ?: return false
        return hote == HOTE || hote.endsWith(".$HOTE")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configurerWebView() {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            // Permet au site de reconnaître l'appli (ex. : ne pas afficher son propre écran de démarrage).
            userAgentString = "$userAgentString SUZY-Android"
        }

        web.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(view: WebView, requete: WebResourceRequest): Boolean {
                val url = requete.url.toString()
                return when {
                    // Liens vers d'autres sites, e-mail, téléphone… : ouverts dans l'appli adaptée.
                    !url.startsWith("http") || !estDuSite(url) -> { ouvrirAilleurs(url); true }
                    // Pas encore connecté : retour à la page de connexion.
                    !estConnecte() && !estPageLibre(url) -> { view.loadUrl(pageConnexion()); true }
                    else -> false
                }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                chargement.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String) {
                premierePageChargee = true
                rafraichir.isRefreshing = false
                chargement.visibility = View.GONE
                CookieManager.getInstance().flush()

                // Sécurité : une page du site réservée aux membres ne s'affiche pas sans connexion.
                if (estDuSite(url) && !estConnecte() && !estPageLibre(url)) {
                    view.loadUrl(pageConnexion())
                    return
                }
                // Sur la page de connexion, coche « Se souvenir de moi » pour rester connecté.
                if (estPageLibre(url)) {
                    view.evaluateJavascript(
                        "document.querySelectorAll('input[name=rememberme]').forEach(function(c){c.checked=true;});",
                        null
                    )
                }
            }

            override fun onReceivedError(view: WebView, requete: WebResourceRequest, erreur: WebResourceError) {
                if (requete.isForMainFrame) {
                    premierePageChargee = true
                    rafraichir.isRefreshing = false
                    afficherHorsLigne(true)
                }
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, progression: Int) {
                chargement.progress = progression
            }

            // Permet d'envoyer une photo ou un fichier depuis un formulaire du site.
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

        // Téléchargement des partitions et documents (avec la connexion de l'utilisateur).
        web.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val nom = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val demande = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType)
                    addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url))
                    addRequestHeader("User-Agent", userAgent)
                    setTitle(nom)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nom)
                }
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(demande)
                Toast.makeText(this, "Téléchargement de « $nom »…", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                ouvrirAilleurs(url)
            }
        }
    }

    private fun ouvrirAilleurs(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Aucune application pour ouvrir ce lien.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun internetDisponible(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun afficherHorsLigne(oui: Boolean) {
        horsLigne.visibility = if (oui) View.VISIBLE else View.GONE
        rafraichir.visibility = if (oui) View.GONE else View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }
}
