package dev.kevin.kevpirogue.style

/**
 * La palette de l'habillage « Proue peinte », en ARGB : le bleu des coques, le jaune et le rouge des
 * frises, le bois sombre des bordés et le brun du fleuve. L'interface en fait ses couleurs Compose ;
 * les contrastes des textes sont vérifiés par les tests du moteur ([ColorScience]).
 */
object ProuePalette {
    /** Peinture de coque, et sa nuance à l'ombre. */
    const val HULL = 0xFF0E6BA8L
    const val HULL_SHADE = 0xFF094B78L

    /** Les deux couleurs des frises. */
    const val FRIEZE = 0xFFF2C230L
    const val RED = 0xFFD7392FL

    /** Bois sombre des bordés (panneaux), ses joints, et la planche d'une rangée posée dessus. */
    const val WOOD = 0xFF3A2A1CL
    const val WOOD_SEAM = 0xFF2B1E13L
    const val WOOD_RAISED = 0xFF4D3826L

    /** Bois brut des pagaies, et son ombre. */
    const val RAW_WOOD = 0xFFC99A5FL
    const val RAW_WOOD_SHADE = 0xFF8E6537L

    /** Peinture à la chaux des lettres, et sa version passée pour les textes secondaires. */
    const val LIME = 0xFFFFF4DCL
    const val LIME_SOFT = 0xFFE9D3AEL
    const val WHITE = 0xFFFFFFFFL

    /** Le fleuve brun, du haut au bas de l'écran, et les traînées de son courant. */
    const val RIVER = 0xFF6F4A2BL
    const val RIVER_DEEP = 0xFF543722L
    const val CURRENT = 0xFFA07A4EL

    /** La calebasse du journal des dés, et son creux. */
    const val CALABASH = 0xFFD08A32L
    const val CALABASH_HOLLOW = 0xFF7A4A18L

    /** Voile sombre sous les fenêtres. */
    const val SCRIM = 0xD91E140BL
}
