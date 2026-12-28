package painter.game.ui;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A rounded panel behind texts and icons, stretched with nine-slice. */
public class Panel extends Sprite {

  public Panel(String look, double x, double y, double width, double height) {
    this.addCostume(look, Art.ui(look));
    this.setNineSlice(16, 16, 16, 16);
    this.setWidth(width);
    this.setHeight(height);
    this.setPosition(x, y);
    this.setLayer(Layer.UI);
    this.disableHitbox();
  }

  /** Corners of {@code inset} picture pixels keep their shape (16 by default). */
  public Panel withSlice(int inset) {
    this.setNineSlice(inset, inset, inset, inset);
    return this;
  }
}
