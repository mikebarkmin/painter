package painter.game.ui;

import java.util.function.Consumer;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Session;

/** A star on a painting: a click hangs it in the gallery or takes it down again. */
public final class StarToggle extends Sprite {

  private final Gallery.Painting painting;
  private final double size;
  private final Consumer<Boolean> changed;
  private double pop;

  /** @param changed told the new state after each click, or null */
  public StarToggle(Gallery.Painting painting, double x, double y, double size, Consumer<Boolean> changed) {
    this.painting = painting;
    this.size = size;
    this.changed = changed;
    this.addCostume("off", Art.ui("star_off"));
    this.addCostume("on", Art.ui("star"));
    this.switchCostume(painting.starred ? "on" : "off");
    this.setSize(size);
    this.setPosition(x, y);
    this.setLayer(Layer.UI);
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button != MouseCode.LEFT) {
      return;
    }
    boolean on = !this.painting.starred;
    Session.gallery.star(this.painting, on);
    Session.profile.afterStar(Session.gallery.paintings().stream().map(p -> p.run).distinct().count());
    this.switchCostume(on ? "on" : "off");
    this.pop = 1;
    painter.game.Sfx.play(this.getStage(), on ? "pickup" : "click", 60);
    if (this.changed != null) {
      this.changed.accept(on);
    }
  }

  @Override
  public void run() {
    // a pop when clicked, a little lift under the pointer
    this.pop = Math.max(0, this.pop - 1.0 / 12);
    double hover = this.isTouchingMousePointer() ? 1.12 : 1;
    this.setSize(this.size * hover * (1 + 0.35 * Math.sin(this.pop * Math.PI)));
  }
}
