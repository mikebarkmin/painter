package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/**
 * A deep breath an enemy left behind: it floats on the floor, bobbing, until the painter walks
 * through it and calms down. It fades away after a while.
 */
public final class Breath extends Sprite {

  /** How long a breath waits, in seconds; it blinks in the last two. */
  private static final double LIFE = 12;

  private final ArenaStage arena;
  private final double baseY;
  private double age;

  public Breath(ArenaStage arena, double x, double y) {
    this.arena = arena;
    this.addCostume("breath", Art.BREATH);
    this.disableHitbox();
    this.setLayer(Layer.FOREGROUND);
    this.setPosition(x, y);
    this.baseY = y;
  }

  @Override
  public void run() {
    this.age += 1.0 / 60;
    // a pop in, then a slow bob
    double pop = Math.min(1, this.age * 5);
    this.setSize(100 * (0.4 + 0.6 * pop) * (1 + 0.04 * Math.sin(this.age * 3)));
    this.setY(this.baseY + 5 * Math.sin(this.age * 2.2));
    if (this.age > LIFE - 2) {
      this.setTransparency(((int) (this.age * 8)) % 2 == 0 ? 0 : 60);
    }
    PainterSprite p = this.arena.painter();
    if (this.arena.isOver() || this.age > LIFE) {
      this.remove();
    } else if (Math.hypot(p.getX() - this.getX(), p.getY() - this.getY()) < 34) {
      this.arena.breathe(this.getX(), this.getY());
      this.remove();
    }
  }
}
