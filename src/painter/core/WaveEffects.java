package painter.core;

import java.util.EnumSet;

/** Active items and their cooldowns belong to one wave, including a wave started from a saved shop. */
public final class WaveEffects {
  private final Run run;
  private final EnumSet<ItemType> items = EnumSet.noneOf(ItemType.class);
  private boolean apronUsed, ghostUsed;
  private double elapsed, ghostUntil, nextGrowth = 8;
  private int strokes;
  private double nextBoost, boostUntil, nextBlot;

  public WaveEffects(Run run) {
    this.run = run;
    this.items.addAll(run.items());
  }

  /** Apply paint rules before tools, guides or enemies inspect the floor. */
  public void prepare(PaintGrid grid) {
    grid.setTemplate(this.run.currentWave().template());
    grid.setPrismatic(this.items.contains(ItemType.PRISMATIC_PALETTE));
    if (this.run.currentWave().isBoss() && this.run.stats().masking > 0) {
      grid.setMask(this.run.currentWave().template().bareMask(grid));
    }
  }

  public boolean mirrored() {
    return this.items.contains(ItemType.MAGIC_MIRROR);
  }

  /** A reflected stroke has half the painted area and damage. */
  public record Reflection(double x, double y, double angle, double radius, double damage) {}

  public static Reflection reflect(double x, double y, double angle, double radius, double damage) {
    return new Reflection(-x, -y, angle + 180, radius * Math.sqrt(0.5), damage * 0.5);
  }

  public record Stroke(double splash, double damage) {}

  /** Count one stroke per tool activation, before it splits into drops or reflections. */
  public Stroke stroke(boolean critical) {
    boolean brush = this.items.contains(ItemType.MASTERS_BRUSH);
    if (brush && ++this.strokes % 5 == 0) {
      return new Stroke(2, 2);
    }
    return critical ? new Stroke(1.6, 2) : new Stroke(brush ? 0.85 : 1, 1);
  }

  /** Speed on the surface under the painter. */
  public double speed(byte cell) {
    if (!this.items.contains(ItemType.SUNFLOWER)) {
      return this.run.stats().speed;
    }
    return this.run.stats().speed * (cell == PaintGrid.EMPTY ? 0.8 : 1.25);
  }

  public boolean ghost() {
    return this.elapsed < this.ghostUntil;
  }

  public boolean changeColour(Paint from, Paint to, double now) {
    if (from == null || from == to || now < this.nextBoost || !this.items.contains(ItemType.COLOUR_WHEEL)) {
      return false;
    }
    this.boostUntil = now + 2;
    this.nextBoost = now + 5;
    return true;
  }

  public double rate(double now) {
    return now < this.boostUntil ? 1.25 : 1;
  }

  public double range(Paint picked) {
    return picked != null && this.items.contains(ItemType.FINE_NOZZLE) ? 1.15 : 1;
  }

  public double spread(Paint picked) {
    return picked != null && this.items.contains(ItemType.FINE_NOZZLE) ? 0.65 : 1;
  }

  public void tick(PaintGrid grid, double dt, double x, double y, boolean moving) {
    this.tick(grid, dt, x, y, moving, null);
  }

  /** Focus costs stress per second, independent of tool count, accuracy, armour and dodge.
   * Returns true if the apron or ghost triggered. */
  public boolean tick(PaintGrid grid, double dt, double x, double y, boolean moving, Paint focusedColour) {
    grid.setFocus(focusedColour);
    this.elapsed += dt;
    grid.tick(dt);
    if (this.items.contains(ItemType.SUNFLOWER) && grid.paintAt(grid.col(x), grid.row(y)) != null) {
      this.run.setHealth(this.run.health() + dt * 0.3);
    }
    if (this.items.contains(ItemType.LIVING_CANVAS) && this.elapsed + 1e-9 >= this.nextGrowth) {
      grid.grow(this.run.stats().dryTime);
      this.nextGrowth += 8;
    }
    if (moving && this.items.contains(ItemType.STUDIO_FAN)) {
      grid.fan(x, y, 100, dt * 0.3);
    }
    return grid.focus() != null && this.hit(dt * this.run.stats().focusStressPerSecond());
  }

  /** Holding Shift trades movement and coverage for control. */
  public static double radiusScale(boolean precise) {
    return precise ? 0.5 : 1;
  }

  public static double spreadScale(boolean precise) {
    return precise ? 0.3 : 1;
  }

  public static double speedScale(boolean precise) {
    return precise ? 0.75 : 1;
  }

  public int blotWait(double now) {
    return (int) Math.ceil(Math.max(0, this.nextBlot - now));
  }

  /** Blot deliberately, so releasing the mouse never erases a good stroke. */
  public boolean blot(PaintGrid grid, double x, double y, double now) {
    if (now < this.nextBlot || !this.items.contains(ItemType.BLOTTING_PAPER) || grid.blot(x, y, 42) == 0) {
      return false;
    }
    this.nextBlot = now + 8;
    return true;
  }

  /** Apply a hit after armour and dodge. The apron absorbs stress before checking for defeat. */
  public boolean hit(double taken) {
    if (this.ghost()) {
      return false;
    }
    double health = this.run.health() - taken;
    double relief = 0.2 * this.run.stats().maxHealth;
    boolean use = !this.apronUsed && health <= relief && this.items.contains(ItemType.SPARE_APRON);
    if (use) {
      this.apronUsed = true;
      health += relief;
    }
    if (health <= 0 && !this.ghostUsed && this.items.contains(ItemType.GHOST_PAINTER)) {
      this.ghostUsed = true;
      this.ghostUntil = this.elapsed + 5;
      health = this.run.stats().maxHealth * 0.5;
      use = true;
    }
    this.run.setHealth(health);
    return use;
  }
}
