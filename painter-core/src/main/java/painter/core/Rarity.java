package painter.core;

public enum Rarity {
  COMMON(60, 0xd8d2c4), RARE(30, 0x4fa3e0), EPIC(10, 0xb05fe0);

  public final int weight;
  public final int rgb;

  Rarity(int weight, int rgb) {
    this.weight = weight;
    this.rgb = rgb;
  }
}
