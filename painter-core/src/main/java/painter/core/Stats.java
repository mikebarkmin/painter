package painter.core;

/** The painter's numbers, as items change them. */
public final class Stats {
  public double maxHealth = 20;
  /** Stage pixels per second. */
  public double speed = 170;
  /** Damage multiplier. */
  public double damage = 1;
  /** Splash radius multiplier. */
  public double area = 1;
  /** Seconds fresh paint stays wet. */
  public double dryTime = 4;
  /** Fire rate multiplier. */
  public double fireRate = 1;
  /** Stage pixels within which paint drops fly to the painter. */
  public double pickupRange = 70;
  /** Paint drop multiplier. */
  public double income = 1;
  /** Each point takes 8% off damage taken, up to 60%. */
  public double armor = 0;
  /** Chance that a cleaner fails to lift a cell of the player's paint. */
  public double cleanResist = 0;
  /** Radius of the paint trail the painter's feet leave, 0 for none. */
  public double footTrail = 0;
  /** Strength of the effects of mixed colours on the floor. */
  public double mixPower = 1;
  /** Fire rate multiplier while standing still. */
  public double stillFireRate = 1;
  /** Extra small dots every splash scatters around itself. */
  public int dots = 0;
  /** The kind of tool the character is good with, or null. */
  public ToolType favourite;

  /** The extra strength of a tool of this kind: the character's favourite is stronger. */
  public double boost(ToolType type) {
    return type == this.favourite ? CharacterType.FAVOURITE_BOOST : 1;
  }

  public double damageTaken(double raw) {
    return raw * (1 - Math.min(0.6, this.armor * 0.08));
  }
}
