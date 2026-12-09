package io.hydrabox.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class SegmentedChoiceRenderTest {
    @Test fun `russian apps routing segments keep final characters visible on phone width`() {
        val first = render(lastLabel = "Только выбранные", selected = "only", widthPx = 720, density = Density(2f))
        val second = render(lastLabel = "Только выбранных", selected = "only", widthPx = 720, density = Density(2f))
        assertDifferent(first, second)
    }

    @Test fun `russian apps routing segments keep final characters visible on narrow screen with large font`() {
        val first = render(lastLabel = "Только выбранные", selected = "only", widthPx = 640, density = Density(2f, 1.3f))
        val second = render(lastLabel = "Только выбранных", selected = "only", widthPx = 640, density = Density(2f, 1.3f))
        assertDifferent(first, second)
    }

    @Test fun `unselected long segment stays unclipped when sibling is selected on narrow screen`() {
        val first = render(lastLabel = "Только выбранные", selected = "bypass", widthPx = 640, density = Density(2f, 1.3f))
        val second = render(lastLabel = "Только выбранных", selected = "bypass", widthPx = 640, density = Density(2f, 1.3f))
        assertDifferent(first, second)
    }

    private fun assertDifferent(first: BufferedImage, second: BufferedImage) {
        assertTrue(
            (0 until first.height).any { y ->
                (0 until first.width).any { x -> first.getRGB(x, y) != second.getRGB(x, y) }
            },
            "the final characters were truncated: different segment labels produced identical renders",
        )
    }

    private fun render(
        lastLabel: String,
        selected: String,
        widthPx: Int,
        density: Density,
    ): BufferedImage {
        val scene =
            ImageComposeScene(width = widthPx, height = 220, density = density) {
                HydraTheme(dark = true) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing),
                    ) {
                        SegmentedChoice(
                            options =
                                listOf(
                                    "off" to "Все",
                                    "bypass" to "Исключить",
                                    "only" to lastLabel,
                                ),
                            selected = selected,
                            onSelect = {},
                        )
                    }
                }
            }
        return try {
            val bytes = requireNotNull(scene.render().encodeToData()).bytes
            ImageIO.read(ByteArrayInputStream(bytes))
        } finally {
            scene.close()
        }
    }
}
