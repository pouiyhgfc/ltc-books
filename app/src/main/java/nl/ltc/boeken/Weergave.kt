package nl.ltc.boeken

import android.content.Context
import androidx.core.content.edit
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.Color
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi

enum class Papier(val naam: String, val vlak: Int, val letter: Int) {
    DONKER("Dark", 0xFF0B0B0C.toInt(), 0xFFD6D6D6.toInt()),
    SEPIA("Sepia", 0xFFF6ECD9.toInt(), 0xFF3B3024.toInt()),
    LICHT("Light", 0xFFFCFCFA.toInt(), 0xFF1B1B1B.toInt()),
}

enum class Letter(val naam: String) { BOEK("From the book"), SCHREEF("Serif"), STRAK("Sans serif") }

enum class Ruimte(val naam: String, val maat: Double?) { BOEK("From the book", null), KRAP("Tight", 1.3), RUIM("Wide", 1.7) }

/** Hoe een boek eruitziet. Geldt voor alle boeken. */
data class Weergave(val grootte: Int = 100, val papier: Papier = Papier.DONKER, val letter: Letter = Letter.BOEK, val ruimte: Ruimte = Ruimte.BOEK, val scrollen: Boolean = false) {
    @OptIn(ExperimentalReadiumApi::class)
    fun voorReadium() = EpubPreferences(
        fontSize = grootte / 100.0,
        theme = when (papier) { Papier.DONKER -> Theme.DARK; Papier.SEPIA -> Theme.SEPIA; Papier.LICHT -> Theme.LIGHT },
        backgroundColor = Color(papier.vlak),
        textColor = Color(papier.letter),
        fontFamily = when (letter) { Letter.BOEK -> null; Letter.SCHREEF -> FontFamily.SERIF; Letter.STRAK -> FontFamily.SANS_SERIF },
        lineHeight = ruimte.maat,
        // een eigen regelafstand werkt alleen zonder de opmaak van de uitgever
        publisherStyles = if (ruimte.maat == null) null else false,
        scroll = scrollen,
    )

    fun bewaar(context: Context) = kast(context).edit {
        putInt("grootte", grootte)
        putString("papier", papier.name)
        putString("letter", letter.name)
        putString("ruimte", ruimte.name)
        putBoolean("scrollen", scrollen)
    }

    companion object {
        private fun kast(context: Context) = context.getSharedPreferences("weergave", Context.MODE_PRIVATE)

        fun lees(context: Context): Weergave = kast(context).run {
            Weergave(
                getInt("grootte", 100).coerceIn(60, 260),
                Papier.entries.firstOrNull { it.name == getString("papier", null) } ?: Papier.DONKER,
                Letter.entries.firstOrNull { it.name == getString("letter", null) } ?: Letter.BOEK,
                Ruimte.entries.firstOrNull { it.name == getString("ruimte", null) } ?: Ruimte.BOEK,
                getBoolean("scrollen", false),
            )
        }
    }
}
