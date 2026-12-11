package painter.game.ui;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/** A text set up in one line, on the UI layer. */
public class Label extends Text {

  public Label(String text, double x, double y, double size, Color color) {
    this(text, x, y, size, color, TextAlign.CENTER, 0);
  }

  public Label(String text, double x, double y, double size, Color color, TextAlign align, double wrapWidth) {
    super(text, x, y, wrapWidth);
    this.setTextSize(size);
    this.setTextColor(color);
    this.setAlign(align);
    this.setLayer(Layer.UI);
  }

  /** Sets the text in the heading font. */
  public Label heading() {
    this.setFont(painter.game.Look.HEADING);
    return this;
  }
}
