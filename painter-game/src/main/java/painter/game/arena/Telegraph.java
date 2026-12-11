package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A warning on the floor: a blinking line where something is about to happen. Only for show. */
final class Telegraph extends Sprite {

  private final ArenaStage arena;
  private final double lifetime;
  private double life;

  /** A line from its centre (x, y), {@code length} long, pointing {@code degrees} (Scratch: 90 is right). */
  Telegraph(ArenaStage arena, double x, double y, double length, double thickness, double degrees, Color color,
      double seconds) {
    this.arena = arena;
    this.lifetime = seconds;
    this.addCostume("white", Art.ui("white"));
    this.setLayer(Layer.BACKGROUND);
    this.setRotationStyle(RotationStyle.ALL_AROUND);
    this.disableHitbox();
    this.setTint(color);
    this.setWidth(length);
    this.setHeight(thickness);
    this.setDirection(degrees);
    this.setPosition(x, y);
  }

  @Override
  public void run() {
    this.life += 1.0 / 60;
    if (this.life >= this.lifetime || this.arena.isOver()) {
      this.remove();
      return;
    }
    // blinks faster as the moment comes
    double k = this.life / this.lifetime;
    this.setTransparency(Math.sin(this.life * (10 + 30 * k)) > 0 ? 20 : 65);
  }
}
