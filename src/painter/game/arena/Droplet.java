package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A droplet of a burst: flies off, slows down and shrinks away. Only for show. */
final class Droplet extends Sprite {

  private final ArenaStage arena;
  private double vx, vy, life;
  private final double lifetime, start;

  Droplet(ArenaStage arena, double x, double y, Color color, double speed) {
    this.arena = arena;
    double a = arena.random().nextDouble() * Math.PI * 2;
    this.vx = Math.cos(a) * speed;
    this.vy = Math.sin(a) * speed + 60;
    this.lifetime = 0.35 + arena.random().nextDouble() * 0.25;
    this.start = 25 + arena.random().nextDouble() * 25;
    this.addCostume("blob", Art.ui("blob"));
    this.setTint(color);
    this.setSize(this.start);
    this.setPosition(x, y);
    this.disableHitbox();
  }

  @Override
  public void run() {
    double dt = 1.0 / 60;
    this.life += dt;
    if (this.life >= this.lifetime || this.arena.isOver()) {
      this.remove();
      return;
    }
    this.vx *= 0.9;
    this.vy = this.vy * 0.9 - 14;
    this.changeX(this.vx * dt);
    this.changeY(this.vy * dt);
    this.setSize(this.start * (1 - this.life / this.lifetime));
  }
}
