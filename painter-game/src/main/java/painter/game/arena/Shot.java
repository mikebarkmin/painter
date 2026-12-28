package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.core.Paint;
import painter.core.Technique;
import painter.game.Art;
import painter.game.Look;

/**
 * A flying bit of paint. It splats where it hits an enemy or at the end of its flight; a lobbed
 * balloon flies over enemies and bursts where it lands; a brush stroke paints its whole way.
 */
public final class Shot extends Sprite {

  private final ArenaStage arena;
  private final Paint color, launchFocus;
  private final double vx, vy, distance, splash, damage, dry, angle;
  /** How its paint looks on the floor: the technique of the tool that fired it. */
  private final Technique technique;
  private final boolean lob, trail;
  private final double baseSize;
  private double flown;
  /** Goes through enemies, hitting each once, instead of splashing on the first. */
  private boolean pierce;
  private final java.util.Set<Enemy> hit = new java.util.HashSet<>();

  /** Makes it go through enemies. */
  void pierce() {
    this.pierce = true;
  }

  public Shot(ArenaStage arena, Paint color, Technique technique, double x, double y, double angle, double distance,
      double speed, double splash, double damage, double dry, boolean lob, boolean trail) {
    this.arena = arena;
    this.technique = technique;
    this.angle = angle;
    this.color = color;
    this.launchFocus = arena.grid().focus();
    this.vx = Math.cos(Math.toRadians(angle)) * speed / 60;
    this.vy = Math.sin(Math.toRadians(angle)) * speed / 60;
    this.distance = distance;
    this.splash = splash;
    this.damage = damage;
    this.dry = dry;
    this.lob = lob;
    this.trail = trail;
    this.addCostume("blob", Art.ui("blob"));
    this.setTint(Look.of(color));
    this.baseSize = lob ? 70 : trail ? 30 : 38;
    this.setSize(this.baseSize);
    this.setLayer(Layer.FOREGROUND);
    this.disableHitbox();
    this.setPosition(x, y);
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    this.setPosition(this.getX() + this.vx, this.getY() + this.vy);
    this.flown += Math.hypot(this.vx, this.vy);
    if (this.trail) {
      this.arena.grid().paint(this.getX(), this.getY(), this.splash * 0.55, this.color, this.dry, this.launchFocus, this.technique, this.angle);
    }
    if (this.lob) {
      double t = Math.min(1, this.flown / this.distance);
      this.setSize(this.baseSize * (1 + 0.7 * Math.sin(Math.PI * t)));
    } else {
      Enemy hit = this.arena.enemyAt(this.getX(), this.getY(), 6);
      if (hit != null && this.pierce) {
        if (this.hit.add(hit)) {
          hit.damage(this.damage);
        }
      } else if (hit != null) {
        hit.damage(this.damage);
        this.splat();
        return;
      }
    }
    if (this.flown >= this.distance || Math.abs(this.getX()) > ArenaStage.HW + 20 || Math.abs(this.getY()) > ArenaStage.HH + 20) {
      this.splat();
    }
  }

  private void splat() {
    painter.game.Sfx.play(this.arena, this.lob ? "pop" : "splat", this.lob ? 60 : 22);
    this.arena.grid().paint(this.getX(), this.getY(), this.splash, this.color, this.dry, this.launchFocus, this.technique, this.angle);
    // a few droplets around it, so a splash does not look like a stamped circle
    int drops = this.splash > 20 ? 3 + this.arena.random().nextInt(4) : this.arena.random().nextInt(2);
    for (int i = 0; i < drops; i++) {
      double a = this.arena.random().nextDouble() * Math.PI * 2;
      double d = this.splash * (0.85 + this.arena.random().nextDouble() * 0.5);
      double r = this.splash * (0.18 + this.arena.random().nextDouble() * 0.22);
      this.arena.grid().paint(this.getX() + Math.cos(a) * d, this.getY() + Math.sin(a) * d, r, this.color, this.dry, this.launchFocus, this.technique, this.angle);
    }
    // the Pointillist's extra dots, scattered a little further out
    for (int i = 0; i < this.arena.getRun().stats().dots; i++) {
      double a = this.arena.random().nextDouble() * Math.PI * 2;
      double d = this.splash * (1.2 + this.arena.random().nextDouble() * 1.6);
      this.arena.grid().paint(this.getX() + Math.cos(a) * d, this.getY() + Math.sin(a) * d,
          Math.max(4, this.splash * 0.45), this.color, this.dry, this.launchFocus, Technique.DABBING, this.angle);
    }
    if (this.lob) {
      this.arena.hitEnemies(this.getX(), this.getY(), this.splash, this.damage);
      this.arena.shake(2.5);
      this.arena.burst(this.getX(), this.getY(), painter.game.Look.of(this.color), 6, 220);
    }
    this.remove();
  }
}
