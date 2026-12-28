package painter.core;

/** How often a tool or an item turns up in the shop. Luck and later waves favour the rarer ones. */
public enum Rarity {
  COMMON(60, 0xd8d2c4), UNCOMMON(30, 0x4fa3e0), RARE(10, 0xb05fe0),
  /** One of a kind: from wave 8, seldom, and never twice. */
  LEGENDARY(0, 0xf09a28);

  public final int weight;
  public final int rgb;

  Rarity(int weight, int rgb) {
    this.weight = weight;
    this.rgb = rgb;
  }

  public String label() {
    return Lang.t("rarity." + this.name().toLowerCase());
  }

  /** How likely this rarity is in the shop at a wave, for a painter with some luck. */
  public double weight(int wave, double luck) {
    if (this == COMMON) {
      return this.weight;
    }
    if (this == LEGENDARY) {
      return wave < 8 ? 0 : (60 + (wave - 8) * 10) * (1 + Math.max(0, luck) * 0.02);
    }
    return (this.weight + wave * 2) * (1 + Math.max(0, luck) * 0.02);
  }
}
