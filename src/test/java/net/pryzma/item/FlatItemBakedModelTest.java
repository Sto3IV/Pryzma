package net.pryzma.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;

class FlatItemBakedModelTest {

    private static final RenderType SOLID_ITEM = RenderTypes.solidMovingBlock();
    private static final BakedQuad.MaterialInfo SOLID_MATERIAL =
            new BakedQuad.MaterialInfo(null, ChunkSectionLayer.SOLID, SOLID_ITEM, SOLID_ITEM, SOLID_ITEM, -1, null, 0);

    @AfterEach
    void tearDown() {
        PrFlatItem.clearCache();
    }

    private static BakedQuad createQuad(Direction direction, float z) {
        return new BakedQuad(
                new Vector3f(0.0F, 0.0F, z),
                new Vector3f(0.0F, 1.0F, z),
                new Vector3f(1.0F, 1.0F, z),
                new Vector3f(1.0F, 0.0F, z),
                0L, 0L, 0L, 0L,
                direction,
                SOLID_MATERIAL);
    }

    @Test
    @DisplayName("PrFlatItem filters out side quads and collapses Z of front/back faces to 0.5F")
    void testFlattenQuads() {
        ItemQuads originalQuads = ItemQuads.split(List.of(
                createQuad(Direction.SOUTH, 0.53125F),
                createQuad(Direction.NORTH, 0.46875F),
                createQuad(Direction.UP, 0.5F),
                createQuad(Direction.DOWN, 0.5F),
                createQuad(Direction.WEST, 0.5F),
                createQuad(Direction.EAST, 0.5F)));

        ItemQuads flatQuads = PrFlatItem.flatten(originalQuads);
        assertNotNull(flatQuads);

        List<BakedQuad> flattened = flatQuads.all();
        assertEquals(2, flattened.size(), "Only front and back faces should be kept");

        for (BakedQuad quad : flattened) {
            assertTrue(quad.direction() == Direction.SOUTH || quad.direction() == Direction.NORTH,
                    "Expected only Z-axis quads, got: " + quad.direction());
            for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
                assertEquals(0.5F, quad.position(i).z(), 0.0001F, "Vertex Z must be flattened to 0.5F");
            }
        }
    }

    @Test
    @DisplayName("PrFlatItem strips all side quads when no Z-axis faces are present")
    void testSideOnlyQuadsReturnEmpty() {
        ItemQuads sideOnly = ItemQuads.split(List.of(
                createQuad(Direction.UP, 0.5F),
                createQuad(Direction.DOWN, 0.5F),
                createQuad(Direction.WEST, 0.5F),
                createQuad(Direction.EAST, 0.5F)));

        ItemQuads flattened = PrFlatItem.flatten(sideOnly);
        assertTrue(flattened.isEmpty());
    }

    @Test
    @DisplayName("PrFlatItem caching returns singleton per ItemQuads and handles empty/null inputs")
    void testModelCache() {
        ItemQuads original = ItemQuads.split(List.of(createQuad(Direction.SOUTH, 0.53125F)));
        ItemQuads flat1 = PrFlatItem.flatten(original);
        ItemQuads flat2 = PrFlatItem.flatten(original);
        assertSame(flat1, flat2, "PrFlatItem.flatten must cache flattened ItemQuads");
        assertSame(ItemQuads.EMPTY, PrFlatItem.flatten(ItemQuads.EMPTY));
        assertNull(PrFlatItem.flatten(null));
    }
}
