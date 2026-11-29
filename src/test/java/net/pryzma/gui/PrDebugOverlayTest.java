package net.pryzma.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.pryzma.PryzmaConfig;
import net.pryzma.render.PrAnimations;

class PrDebugOverlayTest {

    @Test
    void fpsLineReadsAs1x() {
        assertEquals("1449/240 fps (35 updates) T: inf fancy B: 2 GPU: 69%",
                PrDebugOverlay.fpsLine("1449 fps T: inffancy B: 2 GPU: 69%", 240, 35, ""));
    }

    @Test
    void fpsLineSeparatesTheGraphicsModeAndAppendsFlags() {
        assertEquals("60/58 fps (3 updates) T: 60 vsync fabulous fancy-clouds B: 2 sf rr",
                PrDebugOverlay.fpsLine("60 fps T: 60 vsyncfabulous fancy-clouds B: 2", 58, 3, " sf rr"));
        assertEquals("144/90 fps (0 updates) T: 144 fast B: 5", PrDebugOverlay.fpsLine("144 fps T: 144fast B: 5", 90, 0, ""));
        assertEquals("changed by a mod sh", PrDebugOverlay.fpsLine("changed by a mod", 1, 2, " sh"));
    }

    @Test
    void brandBecomesPryzma() {
        assertEquals("Minecraft 1.21.1 (1.21.1/pryzma)", PrDebugOverlay.brand("Minecraft 1.21.1 (1.21.1/neoforge)", "neoforge"));
        assertEquals("Minecraft 1.21.1 (1.21.1/pryzma/snapshot)",
                PrDebugOverlay.brand("Minecraft 1.21.1 (1.21.1/neoforge/snapshot)", "neoforge"));
        assertEquals("Minecraft 1.21.1 (1.21.1/other)", PrDebugOverlay.brand("Minecraft 1.21.1 (1.21.1/other)", "neoforge"));
    }

    @Test
    void versionDebugReadsAs1x() {
        assertEquals("DL: 7, Pryzma_1.21.1_2.2.7", PrDebugOverlay.versionDebug(7, "Pryzma_1.21.1_2.2.7", null));
        assertEquals("Pryzma_1.21.1_2.2.7, BSL_v8.2.09.zip", PrDebugOverlay.versionDebug(-1, "Pryzma_1.21.1_2.2.7", "BSL_v8.2.09.zip"));
    }

    @Test
    void animationCount() {
        assertEquals(", A: 135", PrDebugOverlay.animations(false, 120, 135));
        assertEquals(", A: 120/135", PrDebugOverlay.animations(true, 120, 135));
    }

    @Test
    void runningAnimationsFollowTheirSwitches() {
        int water = PryzmaConfig.prAnimatedWater;
        int lava = PryzmaConfig.prAnimatedLava;
        try {
            PryzmaConfig.prAnimatedWater = 0;
            PryzmaConfig.prAnimatedLava = 0;
            assertTrue(PrAnimations.kindOf(Identifier.withDefaultNamespace("block/water_still")).enabled());
            assertTrue(PrAnimations.kindOf(Identifier.withDefaultNamespace("block/lava_still")).enabled());
            PryzmaConfig.prAnimatedWater = 2;
            assertFalse(PrAnimations.kindOf(Identifier.withDefaultNamespace("block/water_still")).enabled());
            assertTrue(PrAnimations.kindOf(Identifier.withDefaultNamespace("block/lava_still")).enabled());
            assertEquals(0, PrAnimations.countRunning(null));
            assertEquals(0, PrAnimations.countRunning(List.of()));
        } finally {
            PryzmaConfig.prAnimatedWater = water;
            PryzmaConfig.prAnimatedLava = lava;
        }
    }

    @Test
    void memoryLinesGoUnderTheHeapFiguresOnce() {
        List<String> right = new ArrayList<>(List.of("Java: 21.0.5 64bit", "Mem: 30% 1234/4096MB", "Allocation rate: 012MB/s",
                "Allocated: 50% 2048MB", "", "CPU: 24x AMD Ryzen 9 5900X"));
        PrDebugOverlay.insertMemory(right, "Native: 1/2+3MB", "GPU: 4+5MB");
        assertEquals(List.of("Java: 21.0.5 64bit", "Mem: 30% 1234/4096MB", "Allocation rate: 012MB/s", "Allocated: 50% 2048MB",
                "Native: 1/2+3MB", "GPU: 4+5MB", "", "CPU: 24x AMD Ryzen 9 5900X"), right);
        PrDebugOverlay.insertMemory(right, "Native: 9/9+9MB", "GPU: 9+9MB");
        assertEquals(8, right.size());
    }

    @Test
    void farlandsLineGoesUnderTheCountsAndOnlyWhenOn() {
        List<String> left = new ArrayList<>(List.of("Minecraft 1.21.1 (1.21.1/pryzma)", "60 fps T: 60 B: 2", "C: 1/2 D: 12",
                "E: 3/4, B: 0", "P: 5. T: 6, A: 1", "Chunks[C] W: 7"));
        PrDebugOverlay.insertAfterCounts(left, null);
        assertEquals(6, left.size(), "off: no line");
        PrDebugOverlay.insertAfterCounts(left, "Farlands: 64 chunks, idle");
        assertEquals("Farlands: 64 chunks, idle", left.get(5));
        assertEquals("Chunks[C] W: 7", left.get(6));

        List<String> noParticles = new ArrayList<>(List.of("E: 1/2", "x"));
        PrDebugOverlay.insertAfterCounts(noParticles, "F");
        assertEquals(List.of("E: 1/2", "F", "x"), noParticles);
        List<String> neither = new ArrayList<>(List.of("a"));
        PrDebugOverlay.insertAfterCounts(neither, "F");
        assertEquals(List.of("a", "F"), neither);
    }

    /** DebugScreenOverlayMixin and TextureAtlasAccessor: a missing member fails silently or at world load. */
    @Test
    void hookedVanillaMembersExist() throws ReflectiveOperationException {
        assertEquals(void.class, DebugScreenOverlay.class
                .getDeclaredMethod("extractLines", GuiGraphicsExtractor.class, List.class, boolean.class, int.class)
                .getReturnType());
        assertEquals(List.class, TextureAtlas.class.getDeclaredField("animatedTexturesStates").getType());
    }
}
