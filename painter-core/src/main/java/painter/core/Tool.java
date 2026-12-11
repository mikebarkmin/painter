package painter.core;

/**
 * A tool the painter carries: a kind, a primary colour and a tier from 1 to 4. Two equal tools
 * merge into one of the next tier. Red tools hit harder, blue paint dries faster, yellow splashes
 * wider.
 */
public record Tool(ToolType type, Paint color, int tier) {

  public static final int MAX_TIER = 4;

  public Tool {
    if (!color.isPrimary()) {
      throw new IllegalArgumentException("a tool carries a primary colour, not " + color);
    }
    if (tier < 1 || tier > MAX_TIER) {
      throw new IllegalArgumentException("tier " + tier);
    }
  }

  public Tool next() {
    return new Tool(this.type, this.color, this.tier + 1);
  }

  public boolean canMergeWith(Tool other) {
    return this.equals(other) && this.tier < MAX_TIER;
  }

  public double damage(Stats s, double colorBonus) {
    double red = this.color == Paint.RED ? 1.25 + colorBonus : 1;
    return this.type.damage * (1 + 0.6 * (this.tier - 1)) * s.damage * red * s.boost(this.type);
  }

  public double splash(Stats s, double colorBonus) {
    double yellow = this.color == Paint.YELLOW ? 1.2 + colorBonus : 1;
    // a favourite roller rolls wider: its strength is its trail
    double trail = this.type.pattern == ToolType.Pattern.TRAIL ? s.boost(this.type) : 1;
    return this.type.splash * (1 + 0.15 * (this.tier - 1)) * s.area * yellow * trail;
  }

  public double cooldown(Stats s, boolean standingStill) {
    double rate = s.fireRate * (standingStill ? s.stillFireRate : 1) * Math.sqrt(s.boost(this.type));
    return this.type.cooldown * (1 - 0.1 * (this.tier - 1)) / rate;
  }

  public double dryTime(Stats s, double colorBonus) {
    double blue = this.color == Paint.BLUE ? 0.6 / (1 + colorBonus) : 1;
    return s.dryTime * blue;
  }

  public double range() {
    return this.type.range * (1 + 0.1 * (this.tier - 1));
  }

  /** The base price of a tool of this tier. */
  public int price() {
    return this.type.price * (1 << (this.tier - 1));
  }

  public String label() {
    return this.color.label + " " + this.type.label + " " + "I II III IV".split(" ")[this.tier - 1];
  }
}
