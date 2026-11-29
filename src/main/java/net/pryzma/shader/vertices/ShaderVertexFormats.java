package net.pryzma.shader.vertices;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;

public class ShaderVertexFormats {
	public static final VertexFormatElement ENTITY_ELEMENT;
	public static final VertexFormatElement ENTITY_ID_ELEMENT;
	public static final VertexFormatElement MID_TEXTURE_ELEMENT;
	public static final VertexFormatElement TANGENT_ELEMENT;
	public static final VertexFormatElement MID_BLOCK_ELEMENT;

	public static final VertexFormat TERRAIN;
	public static final VertexFormat ENTITY;
	public static final VertexFormat ENTITY_GLINT_SPECIAL;
	public static final VertexFormat GLYPH;
	public static final VertexFormat CLOUDS;

	static {
		TERRAIN = VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("UV2", GpuFormat.RG16_SINT)
			.addAttribute("Normal", GpuFormat.RGBA8_SNORM)
			.addAttribute("mc_Entity", GpuFormat.RG16_SINT)
			.addAttribute("mc_midTexCoord", GpuFormat.RG32_FLOAT)
			.addAttribute("at_tangent", GpuFormat.RGBA8_SNORM)
			.addAttribute("at_midBlock", GpuFormat.RGBA8_SNORM)
			.build();

		ENTITY = VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("UV1", GpuFormat.RG16_SINT)
			.addAttribute("UV2", GpuFormat.RG16_SINT)
			.addAttribute("Normal", GpuFormat.RGBA8_SNORM)
			.addAttribute("iris_Entity", GpuFormat.RGBA16_UINT)
			.addAttribute("mc_midTexCoord", GpuFormat.RG32_FLOAT)
			.addAttribute("at_tangent", GpuFormat.RGBA8_SNORM)
			.build();

		var specialGlint = VertexFormat.builder(0);
		for (VertexFormatElement element : ENTITY.getElements()) {
			specialGlint.addAttribute(element.name(), element.format());
		}
		ENTITY_GLINT_SPECIAL = specialGlint.addAttribute("UV3", GpuFormat.RG32_FLOAT).build();

		GLYPH = VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("UV0", GpuFormat.RG32_FLOAT)
			.addAttribute("UV2", GpuFormat.RG16_SINT)
			.addAttribute("Normal", GpuFormat.RGBA8_SNORM)
			.addAttribute("iris_Entity", GpuFormat.RGBA16_UINT)
			.addAttribute("mc_midTexCoord", GpuFormat.RG32_FLOAT)
			.addAttribute("at_tangent", GpuFormat.RGBA8_SNORM)
			.build();

		CLOUDS = VertexFormat.builder(0)
			.addAttribute("Position", GpuFormat.RGB32_FLOAT)
			.addAttribute("Color", GpuFormat.RGBA8_UNORM)
			.addAttribute("Normal", GpuFormat.RGBA8_SNORM)
			.build();

		ENTITY_ELEMENT = TERRAIN.getElement("mc_Entity");
		ENTITY_ID_ELEMENT = ENTITY.getElement("iris_Entity");
		MID_TEXTURE_ELEMENT = TERRAIN.getElement("mc_midTexCoord");
		TANGENT_ELEMENT = TERRAIN.getElement("at_tangent");
		MID_BLOCK_ELEMENT = TERRAIN.getElement("at_midBlock");
	}

	/**
	 * Computes the byte alignment for chunk {@code UberGpuBuffer} vertex allocations as the LCM of
	 * {@code baseVertexSize}, vanilla {@link DefaultVertexFormat#BLOCK}, and {@link #TERRAIN},
	 * preserving {@code offset % stride == 0} across vanilla and shader-extended terrain rendering.
	 */
	// Celian: "It's just an UberGpuBuffer stride, how cursed can it be?"
	// Ranni: Kept dynamic via getVertexSize() instead of hardcoding 364, so we aren't debugging skewed chunks at 4 AM if attributes change.
	public static int computeAlignedSectionStride(int baseVertexSize) {
		int withVanilla = lcm(baseVertexSize, DefaultVertexFormat.BLOCK.getVertexSize());
		return lcm(withVanilla, TERRAIN.getVertexSize());
	}

	/**
	 * Computes {@code lcm(a, b)} for positive vertex strides, falling back to {@code max(a, b)} if
	 * either input is non-positive.
	 */
	public static int lcm(int a, int b) {
		if (a <= 0 || b <= 0) {
			return Math.max(a, b);
		}
		int x = a;
		int y = b;
		while (y != 0) {
			int t = x % y;
			x = y;
			y = t;
		}
		return Math.multiplyExact(a / x, b);
	}
}
