package net.pryzma.farlands.client.iris;

import org.joml.Matrix4f;

public final class IrisState {
   private static final boolean DH_MOD_PRESENT =
      IrisState.class.getClassLoader().getResource("com/seibel/distanthorizons/api/DhApi.class") != null;
   public static volatile boolean enabled;

   // Celian: Why did world entry throw 'dhProjection undeclared' when Complementary loaded on the title screen?
   // Ranni: You checked runtime IrisState.enabled during shader compilation instead of FarlandsSettings, before prepare() had ever run.
   public static boolean active() {
      return !DH_MOD_PRESENT && net.pryzma.farlands.FarlandsSettings.enabled;
   }
   public static volatile float near = 16.0F;
   public static volatile float far = 4096.0F;
   public static volatile int renderBlocks = 2048;
   public static volatile int depthTex;
   public static volatile int depthTexNoTranslucent;
   public static volatile Matrix4f projection = new Matrix4f();

   private IrisState() {
   }
}
