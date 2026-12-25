package dev.timeyea.creativeinv.core.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TexturePreviewGeometryTest {
    @Test
    void rowPreviewsShowTwoCompleteTilesAtNativeScale() {
        assertEquals(1, TexturePreviewGeometry.ROW_PREVIEW_SCALE);
        assertEquals(ProceduralTextures.PANEL_SIZE * 2, TexturePreviewGeometry.ROW_PREVIEW_WIDTH);
        assertEquals(ProceduralTextures.PANEL_SIZE, TexturePreviewGeometry.ROW_PREVIEW_HEIGHT);
        assertEquals(0, TexturePreviewGeometry.ROW_PREVIEW_WIDTH % ProceduralTextures.PANEL_SIZE);
        assertEquals(0, TexturePreviewGeometry.ROW_PREVIEW_HEIGHT % ProceduralTextures.PANEL_SIZE);
    }

    @Test
    void detailPreviewIsWholeTilesAtIntegerZoomAndNeverFractional() {
        int tile = ProceduralTextures.PANEL_SIZE * TexturePreviewGeometry.DETAIL_SCALE;
        assertEquals(64, tile);
        assertEquals(64, TexturePreviewGeometry.detailHeight());
        assertEquals(192, TexturePreviewGeometry.detailWidth(268));
        assertEquals(128, TexturePreviewGeometry.detailWidth(130));
        assertEquals(64, TexturePreviewGeometry.detailWidth(70));
        assertEquals(0, TexturePreviewGeometry.detailWidth(50));
        assertEquals(192, TexturePreviewGeometry.detailWidth(1024));
        for (int available = 0; available <= 400; available++) {
            int width = TexturePreviewGeometry.detailWidth(available);
            assertEquals(0, width % tile, "width " + width + " from " + available);
            assertTrue(width <= available);
        }
    }
}
