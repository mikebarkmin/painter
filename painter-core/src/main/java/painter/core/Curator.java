package painter.core;

/**
 * The curator who judges the paintings of a run: the difficulty. Each one is stricter than the one
 * before: the floor and the copies must be more complete, the enemies are tougher and come more
 * often. A run won with one is accepted into the gallery, and unlocks the next curator.
 */
public enum Curator {
  JUNIOR(1.0, 1.0, 1.0, 0),
  CURATOR(1.12, 1.25, 0.85, 0.05),
  DIRECTOR(1.25, 1.5, 0.72, 0.1);

  /** How much more of the floor a wave wants. */
  public final double target;
  /** How much tougher enemies are. */
  public final double health;
  /** How much shorter the time between two enemies is (below 1: more enemies). */
  public final double pace;
  /** How much more accurate a boss's copy must be. */
  public final double accuracy;

  Curator(double target, double health, double pace, double accuracy) {
    this.target = target;
    this.health = health;
    this.pace = pace;
    this.accuracy = accuracy;
  }

  public String id() {
    return this.name().toLowerCase(java.util.Locale.ROOT);
  }

  /** The name, as "Mila". */
  public String label() {
    return Lang.t("curator." + this.id());
  }

  /** What they are, as "junior curator". */
  public String role() {
    return Lang.t("curator." + this.id() + ".role");
  }

  /** What they say about the paintings they want. */
  public String quote() {
    return Lang.t("curator." + this.id() + ".quote");
  }

  /** The curator whose acceptance unlocks this one, or null for the first. */
  public Curator previous() {
    return this.ordinal() == 0 ? null : values()[this.ordinal() - 1];
  }

  /** The achievement a run won with this curator earns. */
  public String acceptedAchievement() {
    return "accepted_" + this.id();
  }

  /** How much harder than the first, in words: "+12% goal, +25% enemy health". */
  public String describe() {
    if (this.ordinal() == 0) {
      return Lang.t("curator.easiest");
    }
    return Lang.t("curator.harder", Math.round((this.target - 1) * 100), Math.round((this.health - 1) * 100),
        Math.round((1 / this.pace - 1) * 100));
  }
}
