package painter.core;

/** The painter's numbers, as items change them. */
public final class Stats {
  public double maxHealth = 12;
  /** Stage pixels per second. */
  public double speed = 170;
  /** Damage multiplier. */
  public double damage = 1;
  /** Splash radius multiplier. */
  public double area = 1;
  /** Seconds fresh paint stays wet. */
  public double dryTime = 7;
  /** Fire rate multiplier. */
  public double fireRate = 1;
  /** Stage pixels within which paint drops fly to the painter. */
  public double pickupRange = 70;
  /** Paint drop multiplier. */
  public double income = 1;
  /** Each point takes 8% off damage taken, up to 60%. */
  public double armor = 0;
  /** Each point extends the time a fixed amount of stress buys in boss focus mode by 25%. */
  public double focus = 0;

  public double focusStressPerSecond() {
    return 0.36 / (1 + 0.25 * Math.max(0, this.focus));
  }

  /** Chance that a cleaner fails to lift a cell of the player's paint. */
  public double cleanResist = 0;
  /** Radius of the paint trail the painter's feet leave, 0 for none. */
  public double footTrail = 0;
  /** Strength of the effects of mixed colours on the floor. */
  public double mixPower = 1;
  /** Fire rate multiplier while standing still. */
  public double stillFireRate = 1;
  /** Shot distance multiplier. */
  public double range = 1;
  /** Chance that a hit misses the painter, up to {@link #MAX_DODGE}. */
  public double dodge = 0;
  /** Health back per second during a wave. */
  public double regen = 0;
  /** Chance of a master stroke: a shot that splashes bigger and hits twice as hard. */
  public double crit = 0;
  /** Makes rare things likelier: rare offers in the shop, better tools, extra drops. */
  public double luck = 0;
  /** Extra small dots every splash scatters around itself. */
  public int dots = 0;
  /** Above 0 with stencil tape: on boss waves the white of the copy takes no paint. */
  public double masking = 0;
  /** Skill in each {@link Technique}, by its ordinal: 1 at the start. */
  public final double[] technique = {1, 1, 1, 1, 1};
  /** The kind of tool the character is good with, or null. */
  public ToolType favourite;

  /** The extra strength of a tool of this kind: the character's favourite is stronger. */
  public double boost(ToolType type) {
    return type == this.favourite ? CharacterType.FAVOURITE_BOOST : 1;
  }

  public static final double MAX_DODGE = 0.6;
  /** Stubborn paint holds against cleaners and white at most this often. */
  public static final double MAX_CLEAN_RESIST = 0.6;

  /** Whether a hit misses, for a roll from 0 to 1. */
  public boolean dodges(double roll) {
    return roll < Math.min(MAX_DODGE, this.dodge);
  }

  /** The chance of an extra paint drop from a fallen enemy: a twentieth per ten luck, at most half. */
  public double extraDropChance() {
    return Math.min(0.5, Math.max(0, this.luck) * 0.005);
  }

  /** The painter's skill in a technique. */
  public double skill(Technique t) {
    return this.technique[t.ordinal()];
  }

  public double damageTaken(double raw) {
    return raw * (1 - Math.min(0.6, this.armor * 0.08));
  }
}
