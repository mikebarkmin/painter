package painter.core;

/**
 * A tool the painter carries: a kind and a tier from 1 to 4. Two equal tools merge into one of the
 * next tier. A tool has no colour of its own: it paints in the colour loaded (the wave says which
 * colours there are), and colours only look different. The painter's skill in the tool's technique
 * makes it hit harder and paint more.
 */
public record Tool(ToolType type, int tier) {

  public static final int MAX_TIER = 4;

  public Tool {
    if (tier < 1 || tier > MAX_TIER) {
      throw new IllegalArgumentException("tier " + tier);
    }
  }

  public Tool next() {
    return new Tool(this.type, this.tier + 1);
  }

  public boolean canMergeWith(Tool other) {
    return this.equals(other) && this.tier < MAX_TIER;
  }

  public double damage(Stats s) {
    return this.type.damage * (1 + 0.6 * (this.tier - 1)) * s.damage * s.boost(this.type)
        * s.skill(this.type.technique);
  }

  public double splash(Stats s) {
    // a favourite roller rolls wider: its strength is its trail
    double trail = this.type.pattern == ToolType.Pattern.TRAIL ? s.boost(this.type) : 1;
    // skill in the technique paints more: the splash's area grows with it
    return this.type.splash * (1 + 0.15 * (this.tier - 1)) * s.area * trail
        * Math.sqrt(Math.max(0.1, s.skill(this.type.technique)));
  }

  public double cooldown(Stats s, boolean standingStill) {
    double rate = s.fireRate * (standingStill ? s.stillFireRate : 1) * Math.sqrt(s.boost(this.type));
    return this.type.cooldown * (1 - 0.1 * (this.tier - 1)) / rate;
  }

  public double dryTime(Stats s) {
    if (this.type.setsAtOnce()) {
      return 0.05;
    }
    return s.dryTime;
  }

  /** How far its shots fly for a painter: its own range times theirs. */
  public double range(Stats s) {
    return this.range() * s.range;
  }

  public double range() {
    return this.type.range * (1 + 0.1 * (this.tier - 1));
  }

  /** Hits a second, while walking. */
  public double rate(Stats s) {
    return 1 / this.cooldown(s, false);
  }

  /**
   * What other numbers do for this tool, each as a share more (0.1 is 10% more, negative less):
   * its damage a second, the floor it paints a second (splash area times hits) and its range.
   */
  public record Change(double damage, double paint, double range) {
    /** Whether any of it moves by at least half a percent. */
    public boolean matters() {
      return Math.abs(this.damage) >= 0.005 || Math.abs(this.paint) >= 0.005 || Math.abs(this.range) >= 0.005;
    }
  }

  /** What going from {@code before} to {@code after} does for this tool. */
  public Change change(Stats before, Stats after) {
    double dps0 = this.damage(before) * this.rate(before), dps1 = this.damage(after) * this.rate(after);
    double s0 = this.splash(before), s1 = this.splash(after);
    double paint0 = s0 * s0 * this.rate(before), paint1 = s1 * s1 * this.rate(after);
    return new Change(dps1 / dps0 - 1, paint1 / paint0 - 1, this.range(after) / this.range(before) - 1);
  }

  /** The base price of a tool of this tier. */
  public int price() {
    return this.type.price * (1 << (this.tier - 1));
  }

  public String label() {
    return Lang.t("tool.label", this.type.label(), "I II III IV".split(" ")[this.tier - 1]);
  }
}
