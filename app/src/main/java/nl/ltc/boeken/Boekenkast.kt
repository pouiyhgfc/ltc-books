package nl.ltc.boeken

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size
import java.io.File
import nl.ltc.deel.Document
import org.json.JSONObject
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.coverFitting
import org.readium.r2.shared.publication.services.isRestricted
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

sealed interface Geopend {
    class Boek(val inhoud: Publication) : Geopend
    /** Gekocht met kopieerbeveiliging: alleen de app van de winkel kan het openen. */
    data object Beveiligd : Geopend
    data object Kapot : Geopend
}

/** Opent een e-book met Readium. Een boek mag niets van internet halen (zie LeesActivity); de http-onderdelen zijn er alleen omdat Readium ze verwacht. */
suspend fun Context.openBoek(uri: Uri): Geopend {
    val http = DefaultHttpClient()
    val halen = AssetRetriever(contentResolver, http)
    val adres = uri.toAbsoluteUrl() ?: return Geopend.Kapot
    val bestand = halen.retrieve(adres).getOrElse { return Geopend.Kapot }
    val boek = PublicationOpener(DefaultPublicationParser(this, http, halen, null)).open(bestand, allowUserInteraction = false).getOrElse {
        bestand.close()
        return Geopend.Kapot
    }
    return when {
        boek.isRestricted -> Geopend.Beveiligd.also { boek.close() }
        !boek.conformsTo(Publication.Profile.EPUB) -> Geopend.Kapot.also { boek.close() }
        else -> Geopend.Boek(boek)
    }
}

data class Gegevens(val titel: String, val schrijver: String)

/** Titel, schrijver en kaft van elk boek, één keer uitgelezen en daarna bewaard. */
class Kaftenkast(private val context: Context) {
    private val map = File(context.cacheDir, "kaften").apply { mkdirs() }
    private fun bestand(boek: Document, einde: String) = File(map, "${boek.sleutel.hashCode().toUInt()}-${boek.grootte}.$einde")

    suspend fun gegevens(boek: Document): Gegevens {
        val kaart = bestand(boek, "json")
        if (!kaart.exists()) leesUit(boek)
        val json = runCatching { JSONObject(kaart.readText()) }.getOrDefault(JSONObject())
        return Gegevens(json.optString("titel").ifBlank { boek.titel }, json.optString("schrijver"))
    }

    suspend fun kaft(boek: Document): Bitmap? {
        if (!bestand(boek, "json").exists()) leesUit(boek)
        return bestand(boek, "jpg").takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    }

    private suspend fun leesUit(boek: Document) {
        val json = JSONObject()
        (context.openBoek(boek.uri) as? Geopend.Boek)?.inhoud?.let { inhoud ->
            json.put("titel", inhoud.metadata.title.orEmpty()).put("schrijver", inhoud.metadata.authors.joinToString(", ") { it.name })
            inhoud.coverFitting(Size(420, 640))?.let { beeld -> bestand(boek, "jpg").outputStream().use { beeld.compress(Bitmap.CompressFormat.JPEG, 86, it) } }
            inhoud.close()
        }
        bestand(boek, "json").writeText(json.toString())
    }
}
