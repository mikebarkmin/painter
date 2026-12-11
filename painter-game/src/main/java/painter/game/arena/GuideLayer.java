package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.Template;
import painter.game.Look;

/** Draws a masterpiece's layout with a pen, faintly as a guide on the floor or fully as a thumbnail. */
public final class GuideLayer {

  private final Pen pen = new Pen();

  public GuideLayer(Stage stage, Layer layer) {
    this.pen.setLayer(layer);
    stage.add(this.pen);
  }

  /**
   * Draws {@code template} into the rectangle with its top left corner at (x, y).
   *
   * @param faint 0 for full colours, up to 1 for nearly white
   */
  public void draw(Template template, double x, double y, double w, double h, double faint) {
    for (Template.Area a : template.areas()) {
      Color c = switch (a.want()) {
        case LINE -> faint > 0 ? Look.lighter(Look.INK, 0.55) : Look.INK;
        case BARE -> Look.CANVAS;
        default -> Look.lighter(Look.of(a.want().paint), faint);
      };
      this.rect(x + a.x0() * w, y - a.y0() * h, x + a.x1() * w, y - a.y1() * h, c);
    }
  }

  /** A filled rectangle from (x0, y0) to (x1, y1), y up, drawn as thin horizontal lines. */
  private void rect(double x0, double y0, double x1, double y1, Color c) {
    this.pen.setColor(c);
    this.pen.setSize(3);
    double top = Math.max(y0, y1) - 1.5, bottom = Math.min(y0, y1) + 1.5;
    for (double y = top; y >= bottom; y -= 2) {
      this.pen.setPosition(Math.min(x0, x1) + 1.5, y);
      this.pen.down();
      this.pen.setPosition(Math.max(x0, x1) - 1.5, y);
      this.pen.up();
    }
  }

  public void erase() {
    this.pen.eraseAll();
  }
}
