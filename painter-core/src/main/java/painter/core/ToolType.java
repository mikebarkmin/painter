package painter.core;

/** The kinds of painting tools, with their numbers at tier I. */
public enum ToolType {
  /** Paints a trail under the painter and bumps enemies it rolls over. */
  ROLLER("Roller", Pattern.TRAIL, 16, 0.25, 0, 20, 3, 0, "Paints a wide trail where you walk"),
  /** Three short droplets in a cone. */
  SPRAY("Spray Can", Pattern.CONE, 12, 0.16, 170, 11, 2, 480, "Fast cone of short droplets"),
  /** A slow lobbed balloon with a big splash. */
  BALLOON("Paint Balloon", Pattern.LOB, 20, 1.2, 300, 40, 6, 360, "Lobbed, bursts into a big splash"),
  /** Quick thin strokes that hurt. */
  BRUSH("Fine Brush", Pattern.SHOT, 18, 0.32, 210, 9, 7, 620, "Quick strokes that hurt cleaners"),
  /** A long-range drop for sniping cleaners. */
  PIPETTE("Pipette", Pattern.SHOT, 24, 0.85, 480, 8, 16, 900, "Long-range, heavy hitting drops");

  public enum Pattern {
    TRAIL, CONE, LOB, SHOT
  }

  public final String label;
  public final Pattern pattern;
  public final int price;
  /** Seconds between shots. */
  public final double cooldown;
  /** Stage pixels a shot flies. */
  public final double range;
  /** Splash radius in stage pixels. */
  public final double splash;
  public final double damage;
  /** Stage pixels per second. */
  public final double speed;
  public final String description;

  ToolType(String label, Pattern pattern, int price, double cooldown, double range, double splash, double damage,
      double speed, String description) {
    this.label = label;
    this.pattern = pattern;
    this.price = price;
    this.cooldown = cooldown;
    this.range = range;
    this.splash = splash;
    this.damage = damage;
    this.speed = speed;
    this.description = description;
  }

  /** The picture's name under assets/tools. */
  public String id() {
    return this.name().toLowerCase();
  }
}
