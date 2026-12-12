package net.ranold.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import net.ranold.client.DarknessField.PointLight;

class DarknessFieldTest {

    private static final PointLight LEFT = new PointLight(0.0f, 0.0f, 14.0f, 56.0f);
    private static final PointLight RIGHT = new PointLight(72.0f, 0.0f, 14.0f, 56.0f);

    @Test
    void oneLightKeepsItsFalloff() {
        assertEquals(14.0f, DarknessField.lightAt(0.0f, 0.0f, 0.0f, List.of(LEFT)), 1.0e-4f);
        // smoothstep halfway out
        assertEquals(7.0f, DarknessField.lightAt(28.0f, 0.0f, 0.0f, List.of(LEFT)), 1.0e-4f);
        assertEquals(0.0f, DarknessField.lightAt(56.0f, 0.0f, 0.0f, List.of(LEFT)), 1.0e-4f);
    }

    @Test
    void ambientIsAFloor() {
        assertEquals(9.0f, DarknessField.lightAt(56.0f, 0.0f, 9.0f, List.of(LEFT)), 1.0e-4f);
        assertEquals(14.0f, DarknessField.lightAt(0.0f, 0.0f, 9.0f, List.of(LEFT)), 1.0e-4f);
    }

    // two glows meeting must not leave a crease: no kink midway (taking the brightest made a V there),
    // and between them it is at least what either torch gives alone
    @Test
    void twoLightsBlendWithoutACrease() {
        List<PointLight> both = List.of(LEFT, RIGHT);
        float step = 0.5f;
        float kink = DarknessField.lightAt(36.0f - step, 0.0f, 0.0f, both)
                - 2.0f * DarknessField.lightAt(36.0f, 0.0f, 0.0f, both)
                + DarknessField.lightAt(36.0f + step, 0.0f, 0.0f, both);
        assertTrue(Math.abs(kink) < 0.05f, "kink where the glows meet: " + kink);
        for (float x = 0.0f; x <= 72.0f; x += 1.0f) {
            float light = DarknessField.lightAt(x, 0.0f, 0.0f, both);
            float alone = Math.max(DarknessField.lightAt(x, 0.0f, 0.0f, List.of(LEFT)),
                    DarknessField.lightAt(x, 0.0f, 0.0f, List.of(RIGHT)));
            assertTrue(light >= alone - 1.0e-4f, "darker than one torch at x " + x);
        }
    }

    @Test
    void hueIsWhiteWithoutColoredLight() {
        assertEquals(DarknessField.WHITE, DarknessField.hueAt(0.0f, 0.0f, List.of()));
        assertEquals(DarknessField.WHITE, DarknessField.hueAt(0.0f, 0.0f, List.of(LEFT)));
        // out of reach of a colored light
        assertEquals(DarknessField.WHITE, DarknessField.hueAt(200.0f, 0.0f, List.of(LEFT.withColor(0x58D6FF))));
    }

    @Test
    void hueTakesTheLightsColorBrightestChannelFull() {
        // Polychrome's soul fire: peak channel scaled to 255
        int hue = DarknessField.hueAt(10.0f, 0.0f, List.of(LEFT.withColor(0x58D6FF)));
        assertEquals(0x58D6FF, hue);
        int dim = DarknessField.hueAt(10.0f, 0.0f, List.of(LEFT.withColor(0x2C6B80)));
        assertEquals(255, dim & 0xFF);
    }

    // midway between a blue and a white light of the same strength: half way between their colors
    @Test
    void huesMixByStrength() {
        int hue = DarknessField.hueAt(36.0f, 0.0f, List.of(LEFT.withColor(0x0000FF), RIGHT));
        assertEquals(0x8080FF, hue);
        // nearer the blue one, bluer
        int nearBlue = DarknessField.hueAt(20.0f, 0.0f, List.of(LEFT.withColor(0x0000FF), RIGHT));
        assertTrue(((nearBlue >> 16) & 0xFF) < 0x80, "red " + ((nearBlue >> 16) & 0xFF));
    }

    @Test
    void neverBrighterThanFull() {
        List<PointLight> stacked = List.of(LEFT, LEFT, LEFT, LEFT);
        assertTrue(DarknessField.lightAt(0.0f, 0.0f, 0.0f, stacked) <= 15.0f);
    }
}
