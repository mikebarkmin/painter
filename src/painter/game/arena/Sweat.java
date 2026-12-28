package painter.game.arena;

import java.util.Random;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/**
 * A bead of sweat flung from the painter's brow while Shift focuses on a boss wave: focus costs
 * stress, and this shows it. Only for show, with its own random numbers so the wave's seeded
 * sequence stays the same.
 */
final class Sweat extends Sprite {

  private static final Color BLUE = new Color(120, 190, 255);
  private static final Random RND = new Random();
  private final ArenaStage arena;
  private double vx, vy, life;
  private final double lifetime = 0.45 + RND.nextDouble() * 0.15, start = 46 + RND.nextDouble() * 12;

  Sweat(ArenaStage arena, double x, double y, int side) {
    this.arena = arena;
    this.vx = side * (70 + RND.nextDouble() * 50);
    this.vy = 110 + RND.nextDouble() * 50;
    this.addCostume("blob", Art.ui("blob"));
    this.setTint(BLUE);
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
    this.vy -= 600 * dt;
    this.changeX(this.vx * dt);
    this.changeY(this.vy * dt);
    double left = 1 - this.life / this.lifetime;
    this.setSize(this.start * (0.5 + 0.5 * left));
    this.setTransparency(100 * (1 - Math.min(1, left * 3)));
  }
}
