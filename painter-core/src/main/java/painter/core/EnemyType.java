package painter.core;

/** The cleaners and rival painters. Radii and speeds in stage pixels. */
public enum EnemyType {
  MOP("Mop", 10, 55, 16, false, 2, 1, Role.CLEANER),
  SQUEEGEE("Squeegee", 7, 135, 12, false, 2, 1, Role.CLEANER),
  SPONGE("Sponge", 26, 40, 20, false, 3, 3, Role.CLEANER),
  BUCKET("Water Bucket", 34, 35, 26, true, 3, 4, Role.CLEANER),
  GRAFFITI_KID("Graffiti Kid", 8, 105, 12, false, 1, 2, Role.PAINTER),
  DRIP_BUCKET("Drip Bucket", 22, 45, 15, false, 2, 3, Role.PAINTER),
  GRID_MASTER("The Grid Master", 900, 55, 22, true, 3, 40, Role.BOSS);

  public enum Role {
    CLEANER, PAINTER, BOSS
  }

  public final String label;
  public final double health;
  public final double speed;
  /** Radius of the floor it cleans or paints around itself. */
  public final double reach;
  /** Whether it cleans dry paint too. */
  public final boolean strong;
  /** Contact damage to the painter. */
  public final double contactDamage;
  /** Paint drops it leaves. */
  public final int drops;
  public final Role role;

  EnemyType(String label, double health, double speed, double reach, boolean strong, double contactDamage, int drops,
      Role role) {
    this.label = label;
    this.health = health;
    this.speed = speed;
    this.reach = reach;
    this.strong = strong;
    this.contactDamage = contactDamage;
    this.drops = drops;
    this.role = role;
  }

  /** The picture's name under assets/enemies. */
  public String id() {
    return this.name().toLowerCase();
  }
}
