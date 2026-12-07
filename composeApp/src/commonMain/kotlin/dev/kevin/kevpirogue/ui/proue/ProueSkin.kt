package dev.kevin.kevpirogue.ui.proue

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kit.ui.skin.ButtonSpec
import dev.kevin.kit.ui.skin.GameSkin
import dev.kevin.kit.ui.skin.IconSpec
import dev.kevin.kit.ui.skin.NoticeTone
import dev.kevin.kit.ui.skin.SkinPalette

/**
 * L'habillage « Proue peinte » de Pirogues du fleuve, pièce par pièce pour le gabarit commun :
 *  - la matière : le bois peint des coques (bordés sombres, frises jaune et rouge sur bleu) ;
 *  - le fond : le fleuve brun et son courant ([Fleuve]) ;
 *  - le bouton : une pagaie ([Pagaie]), et une planchette clouée pour les icônes ([Planchette]) ;
 *  - la consigne : une banderole de toile ([Banderole]) ;
 *  - la jauge : une corde à nœuds ([Corde]).
 * Les pièces propres à ce jeu (la pirogue de l'accueil, les objets de bord, le fanion) sont dans ce
 * même dossier et posées directement par les écrans.
 */
object ProueSkin : GameSkin {
    override val palette: SkinPalette = ProueColors.Roles

    @Composable
    override fun Backdrop(
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit,
    ) = Fleuve(modifier, content)

    @Composable
    override fun Panel(
        modifier: Modifier,
        content: @Composable ColumnScope.() -> Unit,
    ) = Bordage(modifier, content)

    @Composable
    override fun Button(
        spec: ButtonSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = Pagaie(spec, onClick, modifier)

    @Composable
    override fun IconButton(
        spec: IconSpec,
        onClick: () -> Unit,
        modifier: Modifier,
    ) = Planchette(spec, onClick, modifier)

    @Composable
    override fun Notice(
        text: String,
        tone: NoticeTone,
        icon: ImageVector?,
        modifier: Modifier,
    ) = Banderole(text, tone, icon, modifier)

    @Composable
    override fun Gauge(
        fraction: Float,
        modifier: Modifier,
    ) = Corde(fraction, modifier)
}
