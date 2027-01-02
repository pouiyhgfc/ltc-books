package nl.ltc.boeken

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.ltc.deel.Blad
import nl.ltc.deel.Blokjes
import nl.ltc.deel.Document
import nl.ltc.deel.Knop
import nl.ltc.deel.Kop
import nl.ltc.deel.Leeg
import nl.ltc.deel.LeesGeheugen
import nl.ltc.deel.LtcKleuren
import nl.ltc.deel.Rij
import nl.ltc.deel.StilleKnop
import nl.ltc.deel.VolScherm
import nl.ltc.deel.document
import nl.ltc.deel.inHetEngels
import nl.ltc.deel.leesDocument
import nl.ltc.deel.openElders
import nl.ltc.deel.toonLtc
import org.json.JSONObject
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.navigator.util.DirectionalNavigationAdapter
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.locateProgression
import org.readium.r2.shared.util.AbsoluteUrl
import nl.ltc.deel.R as Deel

/** De app mag op internet voor updates, een boek niet: geen plaatjes van buiten die verraden dat je leest. */
private fun View.zonderInternet() {
    if (this is WebView) settings.blockNetworkLoads = true
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).zonderInternet()
}

/** Laat één boek zien: uit LTC Boeken zelf, of uit een andere app via Openen met. */
@OptIn(ExperimentalReadiumApi::class)
class LeesActivity : FragmentActivity() {
    private var geopend by mutableStateOf<Geopend?>(null)
    private var wat: Document? = null
    private var boekvlak by mutableStateOf<EpubNavigatorFragment?>(null)
    private var balken by mutableStateOf(false)
    private var plek by mutableStateOf<Locator?>(null)

    override fun attachBaseContext(basis: Context) {
        super.attachBaseContext(basis)
        inHetEngels()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // het boekvlak kan pas weer bestaan als het boek open is, dus Android mag het niet zelf terugzetten; de plek staat in het geheugen
        super.onCreate(null)
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) = v.zonderInternet()
            },
            true,
        )
        val uri = intent.document() ?: return finish()
        lifecycleScope.launch {
            val (document, uit) = withContext(Dispatchers.IO) { leesDocument(uri) to openBoek(uri) }
            wat = document
            geopend = uit
        }
        toonLtc {
            Box(Modifier.fillMaxSize().background(LtcKleuren.vlak0)) {
                when (val nu = geopend) {
                    null -> CircularProgressIndicator(color = LtcKleuren.accent, modifier = Modifier.align(Alignment.Center))
                    Geopend.Beveiligd -> Fout("This book is protected", "It's locked with the store's copy protection. You can only read it in the app where you bought or borrowed it.", uri)
                    Geopend.Kapot -> Fout("This book won't open", "It may be damaged, not fully downloaded, or no longer there.", uri)
                    is Geopend.Boek -> Lezer(nu.inhoud)
                }
            }
        }
    }

    @Composable
    private fun Fout(titel: String, uitleg: String, uri: Uri) = Column {
        Kop("", ::finish)
        Leeg(titel, uitleg, "Try another app") { openElders(uri, EPUB) }
    }

    private fun zetBoekNeer(boek: Publication, weergave: Weergave) {
        if (boekvlak != null || supportFragmentManager.isStateSaved) return
        val begin = wat?.let { LeesGeheugen.van(this)[it.sleutel] }?.plek?.let { runCatching { Locator.fromJSON(JSONObject(it)) }.getOrNull() }
        val maker = EpubNavigatorFactory(boek).createFragmentFactory(
            initialLocator = begin,
            initialPreferences = weergave.voorReadium(),
            listener = object : EpubNavigatorFragment.Listener {
                override fun onExternalLinkActivated(url: AbsoluteUrl) {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url.toString()))) }
                }
            },
        )
        val vlak = maker.instantiate(classLoader, EpubNavigatorFragment::class.java.name) as EpubNavigatorFragment
        supportFragmentManager.beginTransaction().replace(R.id.boekvlak, vlak).commitNow()
        // tikken aan de randen bladert (bij Arabisch vanzelf de andere kant op), tikken in het midden toont de knoppen
        vlak.addInputListener(DirectionalNavigationAdapter(vlak, animatedTransition = true))
        vlak.addInputListener(object : InputListener {
            override fun onTap(event: TapEvent): Boolean {
                balken = !balken
                return true
            }
        })
        boekvlak = vlak
        lifecycleScope.launch {
            vlak.currentLocator.collect {
                plek = it
                wat?.let { boekje -> LeesGeheugen.van(this@LeesActivity).onthoud(boekje.sleutel, it.toJSON().toString(), it.locations.totalProgression?.toFloat() ?: 0f) }
            }
        }
    }

    @Composable
    private fun Lezer(boek: Publication) {
        var weergave by remember { mutableStateOf(Weergave.lees(this)) }
        var inhoudOpen by remember { mutableStateOf(false) }
        var lettersOpen by remember { mutableStateOf(false) }
        val werk = rememberCoroutineScope()
        val vlak = LocalView.current

        LaunchedEffect(balken) {
            val regelaar = WindowCompat.getInsetsController(window, vlak)
            regelaar.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (balken) regelaar.show(WindowInsetsCompat.Type.systemBars()) else regelaar.hide(WindowInsetsCompat.Type.systemBars())
        }
        // het scherm blijft aan zolang je leest, maar niet de hele nacht als je erbij in slaap valt
        LaunchedEffect(plek) {
            vlak.keepScreenOn = true
            delay(10 * 60_000)
            vlak.keepScreenOn = false
        }
        BackHandler(balken) { balken = false }

        Box(Modifier.fillMaxSize().background(Color(weergave.papier.vlak))) {
            AndroidView(
                factory = { FragmentContainerView(it).apply { id = R.id.boekvlak; post { zetBoekNeer(boek, weergave) } } },
                modifier = Modifier.fillMaxSize(),
            )
            if (boekvlak == null) CircularProgressIndicator(color = LtcKleuren.accent, modifier = Modifier.align(Alignment.Center))
            AnimatedVisibility(balken, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
                Box(Modifier.background(LtcKleuren.vlak1)) {
                    Kop(boek.metadata.title.orEmpty(), ::finish) {
                        Knop(Deel.drawable.ic_lijst, "Contents", { inhoudOpen = true })
                        Knop(Deel.drawable.ic_letter, "Text and colour", { lettersOpen = true })
                    }
                }
            }
            AnimatedVisibility(balken, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                Voortgang(plek) { deel -> werk.launch { boek.locateProgression(deel.toDouble())?.let { boekvlak?.go(it) } } }
            }
            if (inhoudOpen) {
                BackHandler { inhoudOpen = false }
                InhoudScherm(boek, plek, { inhoudOpen = false }) { boekvlak?.go(it); inhoudOpen = false; balken = false }
            }
        }
        if (lettersOpen) LettersBlad(weergave, { lettersOpen = false }) {
            weergave = it
            it.bewaar(this)
            boekvlak?.submitPreferences(it.voorReadium())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        (geopend as? Geopend.Boek)?.inhoud?.close()
    }
}

@Composable
private fun Voortgang(plek: Locator?, onNaar: (Float) -> Unit) {
    val echt = plek?.locations?.totalProgression?.toFloat() ?: 0f
    var sleep by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.fillMaxWidth().background(LtcKleuren.vlak1).clickable(enabled = false) {}.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Slider(
            value = sleep ?: echt,
            onValueChange = { sleep = it },
            onValueChangeFinished = { sleep?.let(onNaar); sleep = null },
            colors = SliderDefaults.colors(thumbColor = LtcKleuren.accent, activeTrackColor = LtcKleuren.accent, inactiveTrackColor = LtcKleuren.vlak4),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(plek?.title.orEmpty(), style = MaterialTheme.typography.labelMedium, color = LtcKleuren.neutraal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${((sleep ?: echt) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = LtcKleuren.tekst)
        }
    }
}

/** De inhoudsopgave als één lijst; wat onder een hoofdstuk hoort, springt in. */
fun plat(links: List<Link>, diepte: Int = 0): List<Pair<Link, Int>> = links.flatMap { listOf(it to diepte) + plat(it.children, diepte + 1) }

@Composable
private fun InhoudScherm(boek: Publication, plek: Locator?, onTerug: () -> Unit, onKies: (Link) -> Unit) {
    val regels = remember(boek) { plat(boek.tableOfContents).ifEmpty { boek.readingOrder.map { it to 0 } } }
    val hier = regels.indexOfLast { (link, _) -> plek != null && link.url().removeFragment() == plek.href }
    VolScherm("Contents", onTerug) {
        LazyColumn(state = rememberLazyListState((hier - 2).coerceAtLeast(0)), modifier = Modifier.weight(1f)) {
            items(regels.size) { i ->
                val (link, diepte) = regels[i]
                Rij(link.title?.trim()?.ifEmpty { null } ?: "Part ${i + 1}", "", { onKies(link) }, Modifier.padding(start = (diepte * 18).dp), titelRegels = 2, kleur = if (i == hier) LtcKleuren.accent else LtcKleuren.tekst)
            }
        }
    }
}

@Composable
private fun LettersBlad(nu: Weergave, onSluit: () -> Unit, onKies: (Weergave) -> Unit) {
    Blad("", onSluit) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 18.dp)) {
            StilleKnop("A−", { onKies(nu.copy(grootte = (nu.grootte - 10).coerceAtLeast(60))) }, Modifier.weight(1f), aan = nu.grootte > 60)
            Text("${nu.grootte}%", style = MaterialTheme.typography.titleMedium, color = LtcKleuren.tekst)
            StilleKnop("A+", { onKies(nu.copy(grootte = (nu.grootte + 10).coerceAtMost(260))) }, Modifier.weight(1f), aan = nu.grootte < 260)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            for (papier in Papier.entries) Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(14.dp)).background(Color(papier.vlak))
                    .border(2.dp, if (papier == nu.papier) LtcKleuren.accent else LtcKleuren.lijn, RoundedCornerShape(14.dp)).clickable { onKies(nu.copy(papier = papier)) },
            ) { Text(papier.naam, style = MaterialTheme.typography.labelLarge, color = Color(papier.letter)) }
        }
        Groep("Layout") { Blokjes(listOf(false to "Pages", true to "Scroll"), nu.scrollen, { onKies(nu.copy(scrollen = it)) }) }
        Groep("Font") { Blokjes(Letter.entries.map { it to it.naam }, nu.letter, { onKies(nu.copy(letter = it)) }) }
        Groep("Line spacing") { Blokjes(Ruimte.entries.map { it to it.naam }, nu.ruimte, { onKies(nu.copy(ruimte = it)) }) }
    }
}

@Composable
private fun Groep(naam: String, inhoud: @Composable () -> Unit) {
    Text(naam, style = MaterialTheme.typography.labelMedium, color = LtcKleuren.neutraal, modifier = Modifier.padding(start = 18.dp, top = 8.dp))
    inhoud()
}
