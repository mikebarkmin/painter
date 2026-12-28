package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.game.Art;
import painter.game.Look;

/** A warning on the floor: a blinking disc where a dot is about to fall, filling as it comes. */
final class RingTelegraph extends Sprite {

  private final ArenaStage arena;
  private final double radius, lifetime;
  private double life;

  RingTelegraph(ArenaStage arena, double x, double y, double radius, double seconds) {
    this(arena, x, y, radius, seconds, Look.ENEMY);
  }

  RingTelegraph(ArenaStage arena, double x, double y, double radius, double seconds,
      org.openpatch.scratch.Color colour) {
    this.arena = arena;
    this.radius = radius;
    this.lifetime = seconds;
    this.addCostume("blob", Art.ui("blob"));
    this.setLayer(Layer.BACKGROUND);
    this.disableHitbox();
    this.setTint(colour);
    this.setPosition(x, y);
    this.setSize(10);
  }

  @Override
  public void run() {
    this.life += 1.0 / 60;
    if (this.life >= this.lifetime || this.arena.isOver()) {
      this.remove();
      return;
    }
    double k = this.life / this.lifetime;
    // grows to its full size, blinking faster as the moment comes (the blob is 32 px across)
    this.setSize(100 * this.radius * 2 / 32 * (0.35 + 0.65 * Math.min(1, k * 1.6)));
    this.setTransparency(Math.sin(this.life * (10 + 30 * k)) > 0 ? 35 : 70);
  }
}
