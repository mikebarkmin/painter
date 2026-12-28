package painter.game.ui;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/** A flat coloured rectangle: a white picture stretched and tinted. Positioned by its left edge. */
public class Bar extends Sprite {

  private double left, width, height;

  public Bar(double left, double y, double width, double height, Color color) {
    this(left, y, width, height, color, "white", 0);
  }

  /** A bar with rounded ends: a picture whose ends of {@code slice} pixels keep their shape. */
  public Bar(double left, double y, double width, double height, Color color, String look, int slice) {
    this.addCostume(look, Art.ui(look));
    if (slice > 0) {
      this.setNineSlice(slice, slice, slice, slice);
      this.setSize(100 * height / 24);
    }
    this.disableHitbox();
    this.setLayer(Layer.UI);
    this.setTint(color);
    this.left = left;
    this.height = height;
    this.setHeight(height);
    this.setY(y);
    this.setLength(width);
  }

  /** Stretches the bar to {@code width}, keeping its left edge. */
  public void setLength(double width) {
    this.width = Math.max(0, width);
    if (this.width < 0.5) {
      this.hide();
      return;
    }
    this.show();
    this.setWidth(this.width);
    this.setX(this.left + this.width / 2);
  }

  public void moveTo(double left, double y) {
    this.left = left;
    this.setY(y);
    this.setLength(this.width);
  }

  public double getBarHeight() {
    return this.height;
  }
}
