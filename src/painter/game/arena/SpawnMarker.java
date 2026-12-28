package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.core.EnemyType;
import painter.game.Art;

/** A blinking cross where an enemy appears a moment later, so the painter can step away. */
public final class SpawnMarker extends Sprite {

  private final ArenaStage arena;
  private final EnemyType type;
  private final double healthScale;
  private double left = 0.9;

  public SpawnMarker(ArenaStage arena, EnemyType type, double x, double y, double healthScale) {
    this.arena = arena;
    this.type = type;
    this.healthScale = healthScale;
    this.addCostume("spawn", Art.ui("spawn"));
    this.setLayer(Layer.BACKGROUND);
    this.disableHitbox();
    this.setPosition(x, y);
    if (type.role == EnemyType.Role.BOSS) {
      this.setSize(300);
      this.left = 1.6;
    }
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    this.left -= 1.0 / 60;
    this.setTransparency(((int) (this.left * 8)) % 2 == 0 ? 0 : 70);
    if (this.left <= 0) {
      this.arena.spawn(new Enemy(this.arena, this.type, this.getX(), this.getY(), this.healthScale));
      this.remove();
    }
  }
}
