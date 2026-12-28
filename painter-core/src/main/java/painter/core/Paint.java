package painter.core;

/**
 * The colours of the player's paint. Every colour is a set of primaries (a bit mask): mixing two
 * colours adds their primaries, so red over blue gives purple and all three give mud.
 */
public enum Paint {
  RED(1, 0xe63946),
  BLUE(2, 0x2f5fd0),
  PURPLE(3, 0x7b3fb0),
  YELLOW(4, 0xf6c431),
  ORANGE(5, 0xf2832b),
  GREEN(6, 0x3fa34d),
  MUD(7, 0x7a5a3a),
  /**
   * White: no primaries. It is not paint that stays: wherever it lands the floor is bare again,
   * the painter's own paint and the rivals' alike. It takes the eraser's place.
   */
  WHITE(0, 0xfbf7ee);

  /** The primaries a tool can carry. */
  public static final Paint[] PRIMARIES = {RED, BLUE, YELLOW};

  /** The colour of the rivals' paint, as 0xRRGGBB. */
  public static final int ENEMY_RGB = 0x4b2a6b;

  public final int mask;
  public final int rgb;

  Paint(int mask, int rgb) {
    this.mask = mask;
    this.rgb = rgb;
  }

  /** The colour's name, as on a button: "Red", "Rot". */
  public String label() {
    return Lang.t("paint." + this.name().toLowerCase());
  }

  /** The colour's name inside a sentence: "red", "Rot". */
  public String inline() {
    return Lang.t("paint." + this.name().toLowerCase() + ".inline");
  }

  /** The colour with these primaries; mask 1 to 7 (0 is white). */
  public static Paint ofMask(int mask) {
    for (Paint p : values()) {
      if (p.mask == mask) {
        return p;
      }
    }
    throw new IllegalArgumentException("no paint with primaries " + mask);
  }

  public boolean isPrimary() {
    return this == RED || this == BLUE || this == YELLOW;
  }

  /** Whether this colour has {@code primary} in it. Mud counts for no colour. */
  public boolean contains(Paint primary) {
    return this != MUD && (this.mask & primary.mask) == primary.mask;
  }

  public Paint mix(Paint other) {
    return ofMask(this.mask | other.mask);
  }

  public int red() {
    return this.rgb >> 16 & 0xff;
  }

  public int green() {
    return this.rgb >> 8 & 0xff;
  }

  public int blue() {
    return this.rgb & 0xff;
  }
}
