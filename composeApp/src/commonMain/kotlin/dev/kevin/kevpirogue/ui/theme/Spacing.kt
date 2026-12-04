package dev.kevin.kevpirogue.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Pagaie principale : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 64.dp
    val buttonHeightMedium = 54.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val buttonLip = 5.dp
    val iconButton = 48.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val cardRadius = 20.dp
    val dialogRadius = 28.dp
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val stamp = 64.dp
    val hand = 54.dp
    val messageStrip = 64.dp

    /** Le même bandeau dans la colonne étroite du téléphone couché : une ligne de plus. */
    val messageStripTall = 84.dp

    /** Colonne des barres de course, téléphone couché. */
    val sideColumn = 330.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp
    val chip = 36.dp

    /** Cible tactile minimale d'une pirogue ou du dé sur le fleuve. */
    val minTarget = 46.dp
    val portrait = 64.dp
    val portraitSmall = 52.dp
    val hullSwatch = 64.dp
    val seatsRow = 52.dp
    val seatPortrait = 36.dp
    val seatPortraitSmall = 28.dp
    val seatEmblem = 18.dp
    val seatName = 64.dp
    val journalFace = 28.dp
}
