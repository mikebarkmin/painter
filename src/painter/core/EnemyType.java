package painter.core;

/** The cleaners, the white sprayers and the bosses. Radii and speeds in stage pixels. */
public enum EnemyType {
  MOP(10, 55, 16, false, 2, 1, Role.CLEANER),
  SQUEEGEE(7, 135, 12, false, 2, 1, Role.CLEANER),
  SPONGE(26, 40, 20, false, 3, 3, Role.CLEANER),
  BUCKET(34, 35, 26, true, 3, 4, Role.CLEANER),
  /** Quick and fidgety: always after the paint laid down last. */
  FEATHER_DUSTER(6, 120, 9, false, 1, 1, Role.CLEANER),
  /** Keeps its distance and squirts a patch of wet paint clean from afar; its reach is the patch. */
  SPRAY_BOTTLE(14, 45, 34, false, 1, 2, Role.CLEANER),
  /** Drifts slowly; popped, it washes the wet paint around it, and a big one splits in two. */
  SOAP_BUBBLE(10, 35, 12, false, 1, 2, Role.CLEANER),
  /** Slow and tough: sucks up the paint drops lying about and gives them back when it breaks. */
  VACUUM(45, 30, 24, false, 3, 4, Role.CLEANER),
  GRAFFITI_KID(8, 105, 12, false, 1, 2, Role.PAINTER),
  DRIP_BUCKET(22, 45, 15, false, 2, 3, Role.PAINTER),
  GRID_MASTER(900, 55, 22, true, 3, 40, Role.BOSS),
  /** Rains rings of dots on the painter. */
  DOT_QUEEN(1000, 50, 20, true, 3, 45, Role.BOSS),
  /** A cleaner boss: rubs wide strips of the floor clean in a dash. */
  SMUDGER(1150, 60, 30, true, 4, 50, Role.BOSS),
  STAMP_BARON(900, 50, 22, true, 3, 40, Role.BOSS),
  TIDE_KEEPER(1000, 50, 20, false, 3, 45, Role.BOSS),
  BLOOM_THIEF(1150, 55, 30, true, 4, 50, Role.BOSS),
  /** The last judge: lines, dots and cleaners called in, in turn. */
  CRITIC(1350, 60, 22, true, 4, 60, Role.BOSS);

  public enum Role {
    CLEANER, PAINTER, BOSS
  }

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

  EnemyType(double health, double speed, double reach, boolean strong, double contactDamage, int drops,
      Role role) {
    this.health = health;
    this.speed = speed;
    this.reach = reach;
    this.strong = strong;
    this.contactDamage = contactDamage;
    this.drops = drops;
    this.role = role;
  }

  public String label() {
    return Lang.t("enemy." + this.name().toLowerCase());
  }

  /** The picture's name under assets/enemies. */
  public String id() {
    return this.name().toLowerCase();
  }
}
