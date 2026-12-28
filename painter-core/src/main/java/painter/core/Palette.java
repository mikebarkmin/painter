package painter.core;

import java.util.Locale;

/**
 * The colours a run paints in, chosen at its start. Each palette keeps the three families (a red, a
 * blue, a yellow), so names, keys and mixing stay true, but picks shades that sit well together,
 * mixes chosen to go with them, so every picture, the boss's copies too, holds together. Colours only look different: they change
 * nothing in the game. The first palette is there from the start; the others are unlocked.
 */
public enum Palette {
  /** Coral, cobalt and lemon: bright and warm. */
  MATISSE(null, 0xe4572e, 0x2e5eaa, 0xf3c13a, 0x8a4f7d, 0xf08a3c, 0x4f9a6a, 0x8a6f55),
  /** Rust, slate and ochre: an autumn afternoon. Pass wave 10. */
  AUTUMN("boss_10", 0xb5452c, 0x3d5a80, 0xd9a441, 0x6d4c6b, 0xc9733a, 0x7d8b4a, 0x7a5f45),
  /** Coral pink, deep teal and sand: the seaside. Pass wave 15 with two painters. */
  SEASIDE("duo_15", 0xe07a6f, 0x1f6f8b, 0xe9c27a, 0x8c6a9b, 0xe99a5f, 0x4fa58b, 0x8c7b6b),
  /** Terracotta, cerulean and gold ochre: an old fresco. Star paintings from three runs. */
  FRESCO("gallery_runs", 0xc0503a, 0x4a7fb5, 0xe2b65b, 0x7f5a83, 0xd9824a, 0x7aa36b, 0x8f7a62),
  /** Ruby, sapphire and amber: jewels. Win with three painters. */
  JEWEL("three_wins", 0xc8325a, 0x2b4fa8, 0xf0b429, 0x6a3d9a, 0xe8743b, 0x2f8f6b, 0x6f5a4e);

  /** The achievement that unlocks it, or null when it is there from the start. */
  public final String unlock;
  private final int[] rgb = new int[8];

  Palette(String unlock, int red, int blue, int yellow, int purple, int orange, int green, int mud) {
    this.unlock = unlock;
    int[] byMask = {0xfbf7ee, red, blue, purple, yellow, orange, green, mud};
    System.arraycopy(byMask, 0, this.rgb, 0, 8);
  }

  /** The colour of a paint, as 0xRRGGBB. */
  public int rgb(Paint paint) {
    return this.rgb[paint.mask];
  }

  public String id() {
    return this.name().toLowerCase(Locale.ROOT);
  }

  public String label() {
    return Lang.t("palette." + this.id());
  }

  /** What to do to unlock it; empty when it is there from the start. */
  public String unlockText() {
    return this.unlock == null ? "" : Lang.t("palette.unlock." + this.unlock);
  }

  /** The palette of a run from before palettes were chosen: it followed from the seed. */
  static Palette ofSeed(long seed) {
    return values()[(int) Math.floorMod(seed, (long) values().length)];
  }
}
