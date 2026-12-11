package com.blockblast

import android.graphics.Color

data class GameTheme(
    val name: String,
    val bgTop: Int,
    val bgBot: Int,
    val frame: Int,
    val board: Int,
    val cell1: Int,
    val cell2: Int,
    val cols: IntArray
)

private fun c(hex: Long) = hex.toInt()

private fun pal(c0: Long, c1: Long, c2: Long, c3: Long, c4: Long, c5: Long, c6: Long) =
    intArrayOf(c0.toInt(), c1.toInt(), c2.toInt(), c3.toInt(), c4.toInt(), c5.toInt(), c6.toInt())

private val BASE_THEMES: List<GameTheme> = listOf(
    GameTheme("Hoàng Gia", c(0xFF28378A), c(0xFF111842), c(0xFF2D3D96), c(0xFF10163B), c(0xFF1A2358), c(0xFF1F2A66),
        pal(0xFFEF4747, 0xFFFF9F29, 0xFFF7D126, 0xFF38CB5C, 0xFF2AA8FF, 0xFF945CFF, 0xFFFF579F)),
    GameTheme("Đại Dương", c(0xFF0F4C75), c(0xFF071E3D), c(0xFF1B5E8A), c(0xFF09223B), c(0xFF113254), c(0xFF153B63),
        pal(0xFF00D2FF, 0xFF3A7BD5, 0xFF00F5A0, 0xFF4FACFE, 0xFFFF9A8B, 0xFFFFD26F, 0xFF7F7FD5)),
    GameTheme("Hoàng Hôn", c(0xFF6A1B4D), c(0xFF230B2E), c(0xFF7D245A), c(0xFF2B0E36), c(0xFF3D164A), c(0xFF471B56),
        pal(0xFFFF512F, 0xFFF09819, 0xFFFFD166, 0xFFFF6B8B, 0xFFC850C0, 0xFF4158D0, 0xFFFF8E53)),
    GameTheme("Cyber Neon", c(0xFF1A1040), c(0xFF080518), c(0xFF2D1B69), c(0xFF0D0824), c(0xFF17103B), c(0xFF1E154A),
        pal(0xFFFF007F, 0xFF00F0FF, 0xFF39FF14, 0xFFFFE600, 0xFF9D4EDD, 0xFFFF5E00, 0xFF00BBF9)),
    GameTheme("Rừng Xanh", c(0xFF134E3A), c(0xFF08241B), c(0xFF1B634B), c(0xFF0B2B20), c(0xFF133E2F), c(0xFF184A39),
        pal(0xFF52B788, 0xFF95D5B2, 0xFFFFB703, 0xFFFB8500, 0xFF4CC9F0, 0xFFE63946, 0xFF74C69D)),
    GameTheme("Hoa Anh Đào", c(0xFF6E254B), c(0xFF2B0E21), c(0xFF84315D), c(0xFF341228), c(0xFF481A38), c(0xFF542042),
        pal(0xFFFF758F, 0xFFFFB3C1, 0xFFFFCCD5, 0xFFC77DFF, 0xFFFFD166, 0xFF80ED99, 0xFF72EFDD)),
    GameTheme("Đêm Vàng Kim", c(0xFF2C2518), c(0xFF120F0A), c(0xFF423722), c(0xFF17130C), c(0xFF241E14), c(0xFF2C2518),
        pal(0xFFFFD700, 0xFFFFA500, 0xFFE5B80B, 0xFFF4E285, 0xFFD4AF37, 0xFFFF7F50, 0xFF48CAE4)),
    GameTheme("Bắc Cực", c(0xFF1D3E53), c(0xFF0B1C26), c(0xFF25506B), c(0xFF0E2330), c(0xFF163245), c(0xFF1B3C52),
        pal(0xFF90E0EF, 0xFF00B4D8, 0xFFCAF0F8, 0xFF48CAE4, 0xFF72EFDD, 0xFFFFB703, 0xFFA2D2FF)),
    GameTheme("Núi Lửa", c(0xFF5C1616), c(0xFF210707), c(0xFF731E1E), c(0xFF260909), c(0xFF3A1010), c(0xFF451414),
        pal(0xFFFF3B30, 0xFFFF7B00, 0xFFFFCC00, 0xFFFF5400, 0xFFD90429, 0xFFFF9E00, 0xFF8D99AE)),
    GameTheme("Ngân Hà", c(0xFF2D1B54), c(0xFF0F0821), c(0xFF3C2570), c(0xFF130B29), c(0xFF1F1340), c(0xFF26184D),
        pal(0xFF9D4EDD, 0xFFC77DFF, 0xFF4CC9F0, 0xFFF72585, 0xFF7209B7, 0xFFFFD166, 0xFF4361EE)),
    GameTheme("Kẹo Ngọt", c(0xFF5B2C6F), c(0xFF291233), c(0xFF71388A), c(0xFF30163D), c(0xFF421F54), c(0xFF4D2561),
        pal(0xFFFF6B6B, 0xFFFFD93D, 0xFF6BCB77, 0xFF4D96FF, 0xFFFF85B3, 0xFFB983FF, 0xFF94F3E4)),
    GameTheme("Sa Mạc", c(0xFF6B3E1B), c(0xFF2B1708), c(0xFF824B22), c(0xFF331C0A), c(0xFF472810), c(0xFF543014),
        pal(0xFFF4A261, 0xFFE76F51, 0xFFE9C46A, 0xFF2A9D8F, 0xFFF77F00, 0xFFFCBF49, 0xFF457B9D)),
    GameTheme("Bạc Hà", c(0xFF134E4A), c(0xFF072220), c(0xFF1A635E), c(0xFF092926), c(0xFF113D39), c(0xFF154A45),
        pal(0xFF2EC4B6, 0xFF80FFDB, 0xFFCBF3F0, 0xFFFFBF69, 0xFFFF9F1C, 0xFF56CFE1, 0xFFFF5D8F)),
    GameTheme("Nhung Đỏ", c(0xFF5E1224), c(0xFF24060D), c(0xFF75192E), c(0xFF2B0810), c(0xFF3D0E19), c(0xFF47121F),
        pal(0xFFE63946, 0xFFFF4D6D, 0xFFFFB703, 0xFFFF758F, 0xFFFB5607, 0xFF8338EC, 0xFF4CC9F0)),
    GameTheme("Nhiệt Đới", c(0xFF0D5C63), c(0xFF05292C), c(0xFF13737C), c(0xFF073135), c(0xFF0D464C), c(0xFF10545B),
        pal(0xFF06D6A0, 0xFF118AB2, 0xFFFFD166, 0xFFEF476F, 0xFF73D2DE, 0xFFFF9F1C, 0xFF8AC926)),
    GameTheme("Oải Hương", c(0xFF43326B), c(0xFF1B132E), c(0xFF543F85), c(0xFF201736), c(0xFF2E224D), c(0xFF362859),
        pal(0xFFB892FF, 0xFFFFC2E2, 0xFFFF90B3, 0xFF90E0EF, 0xFFFFE066, 0xFF80ED99, 0xFF70D6FF)),
    GameTheme("Đá Đen", c(0xFF262A36), c(0xFF11131A), c(0xFF343A4A), c(0xFF141720), c(0xFF1E222E), c(0xFF242938),
        pal(0xFFFF595E, 0xFFFFCA3A, 0xFF8AC926, 0xFF1982C4, 0xFF6A4C93, 0xFFFF924C, 0xFF00BBF9)),
    GameTheme("Cực Quang", c(0xFF0F2D3D), c(0xFF06131C), c(0xFF153E54), c(0xFF081824), c(0xFF0E2738), c(0xFF123145),
        pal(0xFF00F5D4, 0xFF00BBF9, 0xFF9B5DE5, 0xFFF15BB5, 0xFFFEE440, 0xFF38B000, 0xFF4361EE)),
    GameTheme("Đào Hồng", c(0xFF70322B), c(0xFF2E120F), c(0xFF873E36), c(0xFF361612), c(0xFF4C211C), c(0xFF592721),
        pal(0xFFFF8A71, 0xFFFFB5A7, 0xFFFCD5CE, 0xFFFFD166, 0xFF84A59D, 0xFFF28482, 0xFF6D597A)),
    GameTheme("Chàm Điện", c(0xFF1E1B6B), c(0xFF0B0A2E), c(0xFF28248A), c(0xFF0E0D38), c(0xFF171552), c(0xFF1C1A61),
        pal(0xFF4CC9F0, 0xFF4361EE, 0xFF7209B7, 0xFFF72585, 0xFFFFBE0B, 0xFF06D6A0, 0xFFFF5400)),
    GameTheme("Ngọc Bích", c(0xFF14452F), c(0xFF071C13), c(0xFF1C5C3F), c(0xFF0A2418), c(0xFF113625), c(0xFF15422D),
        pal(0xFF2DC653, 0xFF6EDE8A, 0xFFFFD166, 0xFF4EA8DE, 0xFFFF7B00, 0xFFE5383B, 0xFF9D4EDD)),
    GameTheme("San Hô", c(0xFF63263A), c(0xFF260D15), c(0xFF7A3149), c(0xFF2E101A), c(0xFF421826), c(0xFF4F1D2D),
        pal(0xFFFF6F61, 0xFFFF9671, 0xFFFFC75F, 0xFF00C9A7, 0xFF4D8076, 0xFFC34A36, 0xFF845EC2)),
    GameTheme("Biển Đêm", c(0xFF162447), c(0xFF090F21), c(0xFF1F3363), c(0xFF0B1329), c(0xFF121E3D), c(0xFF17254A),
        pal(0xFFE43F5A, 0xFF4EA8DE, 0xFFFFD166, 0xFF06D6A0, 0xFF9D4EDD, 0xFFFF8C42, 0xFF72EFDD)),
    GameTheme("Đồng Cổ", c(0xFF4D2E1E), c(0xFF1F110A), c(0xFF633B27), c(0xFF26150D), c(0xFF382014), c(0xFF422719),
        pal(0xFFD97706, 0xFFF59E0B, 0xFFFBBF24, 0xFFEF4444, 0xFF10B981, 0xFF3B82F6, 0xFFEC4899)),
    GameTheme("Quả Mọng", c(0xFF4A154B), c(0xFF1E071F), c(0xFF5E1C60), c(0xFF240925), c(0xFF361038), c(0xFF401342),
        pal(0xFFFF2E63, 0xFF08D9D6, 0xFFFFD369, 0xFFAA96DA, 0xFFFC5185, 0xFF3FC1C9, 0xFFA8E6CF)),
    GameTheme("Cam Chanh", c(0xFF2B4C1E), c(0xFF11210B), c(0xFF386127), c(0xFF15290E), c(0xFF203B16), c(0xFF27471B),
        pal(0xFFFF9F1C, 0xFFFFBF69, 0xFFD9ED92, 0xFF99D98C, 0xFF52B69A, 0xFFFF595E, 0xFF1982C4)),
    GameTheme("Mận Chín", c(0xFF3D1E4D), c(0xFF170B1F), c(0xFF4F2863), c(0xFF1C0E26), c(0xFF2B1638), c(0xFF331B42),
        pal(0xFFE056FD, 0xFF686DE0, 0xFFF0932B, 0xFFEB4D4B, 0xFF6AB04C, 0xFF22A6B3, 0xFFF9CA24)),
    GameTheme("Sông Băng", c(0xFF1B3B5A), c(0xFF0B1929), c(0xFF244C73), c(0xFF0E1F33), c(0xFF152D47), c(0xFF1A3654),
        pal(0xFF38BDF8, 0xFF818CF8, 0xFF34D399, 0xFFFBBF24, 0xFFF472B6, 0xFFA78BFA, 0xFF2DD4BF)),
    GameTheme("Tre Xanh", c(0xFF264027), c(0xFF0F1C10), c(0xFF325433), c(0xFF132414), c(0xFF1C331E), c(0xFF223D24),
        pal(0xFF70E000, 0xFF38B000, 0xFFFFD166, 0xFF00BBF9, 0xFFFF6B6B, 0xFF9D4EDD, 0xFF4CC9F0)),
    GameTheme("Thạch Anh Tím", c(0xFF3B1F5E), c(0xFF160A26), c(0xFF4D297A), c(0xFF1B0D2E), c(0xFF291545), c(0xFF311952),
        pal(0xFFB5179E, 0xFF7209B7, 0xFF480CA8, 0xFF4CC9F0, 0xFFF72585, 0xFFFFD166, 0xFF06D6A0))
)


private val EXTRA_THEME_NAMES = listOf(
    "Neon Tokyo", "Blueberry Ice", "Galaxy Bloom", "Mint Royale", "Solar Flare",
    "Pink Voltage", "Deep Space", "Emerald City", "Peach Paradise", "Arctic Glow",
    "Midnight Rose", "Lava Crystal", "Electric Ocean", "Violet Dream", "Golden Hour",
    "Candy Galaxy", "Jade Dragon", "Coral Reef", "Moonlight", "Firefly Forest",
    "Digital Sunset", "Sakura Night", "Tropical Punch", "Silver Storm", "Ruby Sky",
    "Lavender Mist", "Citrus Pop", "Cosmic Dust", "Frostbite", "Dragon Fruit",
    "Prism Wave", "Velvet Sky", "Aqua Pulse", "Amber Glow", "Orchid Night",
    "Rainforest", "Starlight", "Mango Splash", "Glacier", "Cherry Soda",
    "Quantum Pink", "Blue Flame", "Mystic Teal", "Rose Quartz", "Solar Kingdom",
    "Iris Garden", "Lemon Fizz", "Ocean Pearl", "Crimson Dawn", "Pixel Party",
    "Nebula Core", "Jungle Beat", "Ice Lantern", "Peony Dream", "Copper Moon",
    "Electric Lime", "Dreamscape", "Berry Frost", "Sapphire", "Aurora Fire",
    "Opal Light", "Neon Sakura", "Deep Lagoon", "Sunset Drive", "Magic Amethyst",
    "Cobalt Rush", "Pine Shadow", "Bubblegum", "Stellar Gold", "Rainbow Circuit"
)

private fun hueShift(color: Int, degrees: Float, sat: Float = 1f, value: Float = 1f): Int {
    val hsv = FloatArray(3)
    Color.colorToHSV(color, hsv)
    hsv[0] = (hsv[0] + degrees) % 360f
    hsv[1] = (hsv[1] * sat).coerceIn(0f, 1f)
    hsv[2] = (hsv[2] * value).coerceIn(0f, 1f)
    return Color.HSVToColor(Color.alpha(color), hsv)
}

val THEMES: List<GameTheme> = BASE_THEMES + EXTRA_THEME_NAMES.mapIndexed { i, name ->
    val base = BASE_THEMES[i % BASE_THEMES.size]
    val shift = (31f + i * 47f) % 360f
    GameTheme(
        name,
        hueShift(base.bgTop, shift, 1.12f, 1.08f),
        hueShift(base.bgBot, shift, 1.10f, 0.92f),
        hueShift(base.frame, shift, 1.12f, 1.08f),
        hueShift(base.board, shift, 1.10f, 0.95f),
        hueShift(base.cell1, shift, 1.08f, 1.05f),
        hueShift(base.cell2, shift, 1.08f, 1.05f),
        IntArray(7) { k -> hueShift(base.cols[k], shift + k * 2.5f, 1.08f, 1.04f) }
    )
}
