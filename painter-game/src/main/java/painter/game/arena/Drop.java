package painter.game.arena;

import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A drop of paint, the shop's currency. It scatters, then flies to the painter when near. */
public final class Drop extends Sprite {

  private final ArenaStage arena;
  private double vx, vy;
  private boolean homing;

  public Drop(ArenaStage arena, double x, double y) {
    this.arena = arena;
    this.addCostume("drop", Art.DROP);
    this.disableHitbox();
    this.setPosition(x, y);
    double a = arena.random().nextDouble() * Math.PI * 2, v = 1 + arena.random().nextDouble() * 2.5;
    this.vx = Math.cos(a) * v;
    this.vy = Math.sin(a) * v;
  }

  /** Flies to the painter no matter how far, as at the end of a wave. */
  public void callHome() {
    this.homing = true;
  }

  @Override
  public void run() {
    PainterSprite p = this.arena.painter();
    double dx = p.getX() - this.getX(), dy = p.getY() - this.getY(), d = Math.hypot(dx, dy);
    if (!this.homing && d < this.arena.getRun().stats().pickupRange) {
      this.homing = true;
    }
    if (this.homing) {
      double step = Math.min(d, 7);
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
