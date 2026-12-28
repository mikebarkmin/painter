package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.core.BossAttack;
import painter.game.Art;
import painter.game.Look;

/** Translucent warnings stay visible over painted cells. Later impacts start fainter. */
final class MarkWarning extends Sprite {
  private final Enemy boss;
  private final BossAttack.Mark mark;

  MarkWarning(Enemy boss, BossAttack.Mark mark) {
    this.boss = boss;
    this.mark = mark;
    this.addCostume("mark", Art.ui(mark.effect() == BossAttack.Effect.ERASE ? "blob" : "white"));
    this.setLayer(Layer.FOREGROUND);
    this.disableHitbox();
    this.setPosition(mark.x(), mark.y());
    // The circular blob fills 27 of its 32 logical pixels. The white square fills all of them.
    double scale = mark.effect() == BossAttack.Effect.ERASE ? 32.0 / 27 : 1;
    this.setWidth(mark.width() * scale);
    this.setHeight(mark.height() * scale);
    this.setTint(colour(mark));
    this.setTransparency(80);
  }

  static Color colour(BossAttack.Mark mark) {
    return switch (mark.effect()) {
      case WHITE -> Look.ENEMY; // a white stamp, warned of in the bosses' purple
      case WASH -> Look.rgb(0x159ada);
      case ERASE -> Look.BAD;
    };
  }

  @Override
  public void run() {
    double left = this.boss.warningLeft(this.mark);
    if (left <= 1e-9) {
      this.remove();
      return;
    }
    this.setTransparency(42 + 35 * Math.min(1, left) + 10 * Math.sin(24 * left));
  }
}
