package nl.ltc.boeken

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.ltc.deel.ALLE_BESTANDEN
import nl.ltc.deel.UpdateRegel
import nl.ltc.deel.Balk
import nl.ltc.deel.Document
import nl.ltc.deel.Knop
import nl.ltc.deel.Kop
import nl.ltc.deel.Kopje
import nl.ltc.deel.Leeg
import nl.ltc.deel.LeesGeheugen
import nl.ltc.deel.Leesplek
import nl.ltc.deel.LtcActivity
import nl.ltc.deel.LtcKleuren
import nl.ltc.deel.MapKeuze
import nl.ltc.deel.MappenScherm
import nl.ltc.deel.MenuBlad
import nl.ltc.deel.MenuRegel
import nl.ltc.deel.MetAlleBestanden
import nl.ltc.deel.Plaatje
import nl.ltc.deel.ZoekKop
import nl.ltc.deel.deel
import nl.ltc.deel.leesDocumenten
import nl.ltc.deel.magMap
import nl.ltc.deel.meld
import nl.ltc.deel.past
import nl.ltc.deel.prullenbak
import nl.ltc.deel.toonLtc
import nl.ltc.deel.wijzigingen
import nl.ltc.deel.R as Deel

const val EPUB = "application/epub+zip"

class MainActivity : LtcActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        toonLtc {
            MetAlleBestanden("LTC Books", "Android only shows e-books to apps with access to all files. Turn that on in the next screen and go back. Your books never leave your phone.") { Boekenplank() }
        }
    }
}

class BoekenModel(app: Application) : AndroidViewModel(app) {
    /** null zolang er nog niet gelezen is */
    val alles = MutableStateFlow<List<Document>?>(null)
    val keuze = MapKeuze(app, mapOf("" to true))
    val geheugen = LeesGeheugen.van(app)
    val kast = Kaftenkast(app)
    /** Titels en schrijvers, om op te zoeken; loopt vol terwijl de boeken worden uitgelezen. */
    val gegevens = MutableStateFlow<Map<String, Gegevens>>(emptyMap())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val lezer = app.contentResolver
            alles.value = lezer.leesDocumenten(".epub")
            lezer.wijzigingen(ALLE_BESTANDEN).collect { alles.value = lezer.leesDocumenten(".epub") }
        }
        viewModelScope.launch(Dispatchers.IO) {
            alles.collectLatest { boeken ->
                for (boek in boeken.orEmpty()) if (boek.sleutel !in gegevens.value) gegevens.value += boek.sleutel to kast.gegevens(boek)
            }
        }
    }
}

private fun Context.openLezer(boek: Document) = startActivity(Intent(this, LeesActivity::class.java).setDataAndType(boek.uri, EPUB))

@Composable
private fun Boekenplank(model: BoekenModel = viewModel()) {
    val context = LocalContext.current
    val alles by model.alles.collectAsStateWithLifecycle()
    val regels by model.keuze.regels.collectAsStateWithLifecycle()
    val plekken by model.geheugen.plekken.collectAsStateWithLifecycle()
    val gegevens by model.gegevens.collectAsStateWithLifecycle()
    var zoekt by rememberSaveable { mutableStateOf<String?>(null) }
    var mappenOpen by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Document?>(null) }
    var weg by remember { mutableStateOf<Document?>(null) }
    LaunchedEffect(weg) { if (weg != null) { delay(8_000); weg = null } }
    BackHandler(zoekt != null) { zoekt = null }

    // hetzelfde boek in twee mappen is één boek
    val zichtbaar = remember(alles, regels) { alles.orEmpty().filter { magMap(it.map, regels) }.distinctBy { it.sleutel } }
    val lijst = remember(zichtbaar, zoekt, gegevens) {
        val vraag = zoekt.orEmpty()
        if (vraag.isBlank()) zichtbaar else zichtbaar.filter { past(vraag, it.naam, gegevens[it.sleutel]?.titel.orEmpty(), gegevens[it.sleutel]?.schrijver.orEmpty()) }
    }
    val bezig = remember(lijst, plekken) { lijst.filter { it.sleutel in plekken }.sortedByDescending { plekken[it.sleutel]?.wanneer } }
    val rest = remember(lijst, plekken) { lijst.filter { it.sleutel !in plekken } }

    Box(Modifier.fillMaxSize().background(LtcKleuren.vlak0)) {
        Column {
            if (zoekt != null) ZoekKop(zoekt.orEmpty(), "Search by title or author", { zoekt = it }, { zoekt = null })
            else Kop("Books") {
                Knop(Deel.drawable.ic_zoeken, "Search", { zoekt = "" })
                Knop(Deel.drawable.ic_instellingen, "Settings", { mappenOpen = true })
            }
            UpdateRegel()
            when {
                alles == null -> Unit
                zichtbaar.isEmpty() -> Leeg("No books yet", "Put an e-book (epub) in Downloads and it shows up here.", if (alles.isNullOrEmpty()) null else "Choose folders") { mappenOpen = true }
                else -> LazyVerticalGrid(
                    GridCells.Adaptive(104.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 90.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (lijst.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text("Nothing found", style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.neutraal) }
                    if (bezig.isNotEmpty()) {
                        item(key = "bezig", span = { GridItemSpan(maxLineSpan) }) { Kopje("Continue reading", 0.dp) }
                        items(bezig, key = { it.sleutel }) { Kaart(it, model.kast, plekken[it.sleutel], { context.openLezer(it) }) { menu = it } }
                    }
                    if (rest.isNotEmpty()) {
                        if (bezig.isNotEmpty()) item(key = "rest", span = { GridItemSpan(maxLineSpan) }) { Kopje("All books", 0.dp) }
                        items(rest, key = { it.sleutel }) { Kaart(it, model.kast, null, { context.openLezer(it) }) { menu = it } }
                    }
                }
            }
        }
        weg?.let { boek ->
            Balk("Moved to trash", "Undo", Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                if (!context.contentResolver.prullenbak(boek.uri, weg = false)) context.meld("Couldn't undo. Look in the trash of your file manager.")
                weg = null
            }
        }
        if (mappenOpen) {
            BackHandler { mappenOpen = false }
            val aantallen = remember(alles) { alles.orEmpty().groupingBy { it.map }.eachCount() }
            MappenScherm(model.keuze, aantallen, "book" to "books", "Turn a folder off if you don't want to see its books.", metVerwijderRecht = false) { mappenOpen = false }
        }
    }
    menu?.let { boek ->
        MenuBlad(gegevens[boek.sleutel]?.titel ?: boek.titel, { menu = null }, buildList {
            add(MenuRegel("Share", Deel.drawable.ic_delen) { context.deel(boek.uri, EPUB) })
            if (boek.sleutel in plekken) add(MenuRegel("Remove from Continue reading", Deel.drawable.ic_sluiten) { model.geheugen.vergeet(boek.sleutel) })
            add(MenuRegel("Move to trash", Deel.drawable.ic_verwijderen) { if (context.contentResolver.prullenbak(boek.uri, weg = true)) weg = boek else context.meld("This file can't be deleted") })
        })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Kaart(boek: Document, kast: Kaftenkast, plek: Leesplek?, onClick: () -> Unit, onMeer: () -> Unit) {
    val wat by produceState(Gegevens(boek.titel, ""), boek.sleutel) { value = withContext(Dispatchers.IO) { kast.gegevens(boek) } }
    Column(Modifier.clip(RoundedCornerShape(10.dp)).combinedClickable(onClick = onClick, onLongClick = onMeer, onLongClickLabel = "More")) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.68f).clip(RoundedCornerShape(10.dp))) {
            Plaatje(boek.sleutel, Modifier.fillMaxSize(), anders = {
                Text(wat.titel, style = MaterialTheme.typography.labelLarge, color = LtcKleuren.tekst, textAlign = TextAlign.Center, maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(10.dp))
            }) { kast.kaft(boek) }
            if (plek != null) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(LtcKleuren.vlak0.copy(alpha = 0.7f))) {
                Box(Modifier.fillMaxWidth(plek.deel.coerceIn(0f, 1f)).height(4.dp).background(LtcKleuren.accent))
            }
        }
        Text(wat.titel, style = MaterialTheme.typography.labelLarge, color = LtcKleuren.tekst, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        if (wat.schrijver.isNotEmpty()) Text(wat.schrijver, style = MaterialTheme.typography.labelMedium, color = LtcKleuren.neutraal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
