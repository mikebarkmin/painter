package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A drop of paint, the shop's currency. It scatters, then flies to the painter when near. */
public final class Drop extends Sprite {

  private final ArenaStage arena;
  private double vx, vy;
  private boolean homing;
  /** Called home at the end of a wave: waits this long, then speeds up toward the painter. */
  private double wait = -1, speed = 7;

  public Drop(ArenaStage arena, double x, double y) {
    this.arena = arena;
    this.addCostume("drop", Art.DROP);
    this.disableHitbox();
    this.setLayer(Layer.FOREGROUND);
    this.setPosition(x, y);
    double a = arena.random().nextDouble() * Math.PI * 2, v = 1 + arena.random().nextDouble() * 2.5;
    this.vx = Math.cos(a) * v;
    this.vy = Math.sin(a) * v;
  }

  /** Flies to the painter no matter how far, as at the end of a wave: after {@code delay} seconds, faster and faster. */
  public void callHome(double delay) {
    this.wait = delay;
    this.speed = 2;
  }

  /**
   * Pulled towards (x, y) by a vacuum within {@code range}, harder the nearer it is; unless it is
   * already flying to the painter. Returns true when it reached (x, y) and is gone, swallowed.
   */
  boolean pullTowards(double x, double y, double range) {
    if (this.homing || this.wait >= 0) {
      return false;
    }
    double dx = x - this.getX(), dy = y - this.getY(), d = Math.hypot(dx, dy);
    if (d > range) {
      return false;
    }
    if (d < 12) {
      this.remove();
      return true;
    }
    double step = Math.min(d, 1 + 4 * (1 - d / range));
    this.setPosition(this.getX() + dx / d * step, this.getY() + dy / d * step);
    return false;
  }

  @Override
  public void run() {
    PainterSprite p = this.arena.painter();
    double dx = p.getX() - this.getX(), dy = p.getY() - this.getY(), d = Math.hypot(dx, dy);
    if (this.wait >= 0) {
      this.wait -= 1.0 / 60;
      if (this.wait < 0) {
        this.homing = true;
      }
    }
    if (!this.homing && this.wait < 0 && d < this.arena.getRun().stats().pickupRange) {
      this.homing = true;
    }
    if (this.homing) {
      if (this.speed < 7 || this.arena.isOver()) {
        this.speed = Math.min(26, this.speed * 1.13); // called home: speeds up
      }
      double step = Math.min(d, this.speed);
      this.setPosition(this.getX() + dx / d * step, this.getY() + dy / d * step);
      if (d < 14) {
        this.arena.collect();
        this.remove();
      }
    } else {
      this.setPosition(this.getX() + this.vx, this.getY() + this.vy);
      this.vx *= 0.9;
      this.vy *= 0.9;
    }
  }
}
