package painter.game.ui;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import painter.game.Art;
import painter.game.Look;

/**
 * A volume from 0 to 100 in the HUD's style: a name, a dark track with a gold fill, a round knob
 * and the value in percent. Click or drag along the track; {@code onChange} hears every change,
 * {@code onRelease} the moment the knob is let go (to save, or to play a sample sound).
 */
public class Slider extends Sprite {

  private static final double TRACK_H = 18;

  private final double left, width, y;
  private final Label name, number;
  private final Bar track, fill;
  private final DoubleConsumer onChange;
  private final Runnable onRelease;
  private double value;
  private boolean dragging;

  /**
   * @param left where the name starts
   * @param trackLeft where the track starts
   * @param width the track's width
   */
  public Slider(String text, double left, double trackLeft, double width, double y, double value,
      DoubleConsumer onChange, Runnable onRelease) {
    this.left = trackLeft;
    this.width = width;
    this.y = y;
    this.onChange = onChange;
    this.onRelease = onRelease;
    this.name = new Label(text, left, y + 2, Look.TEXT, Look.INK, TextAlign.LEFT, 0);
    this.number = new Label("", trackLeft + width + 22, y + 2, Look.TEXT, Look.INK, TextAlign.LEFT, 0);
    this.track = new Bar(trackLeft, y, width, TRACK_H, Look.WHITE, "track", 12);
    this.fill = new Bar(trackLeft, y, width, TRACK_H, Look.GOLD, "pill", 12);
    this.addCostume("knob", Art.ui("blob"));
    this.setSize(80);
    this.setLayer(Layer.UI);
    this.setValue(value);
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.name);
    this.getStage().add(this.track);
    this.getStage().add(this.fill);
    this.getStage().add(this.number);
    // the knob above the track
    this.goToFrontLayer();
  }

  @Override
  public void whenRemovedFromStage() {
    this.name.remove();
    this.track.remove();
    this.fill.remove();
    this.number.remove();
  }

  public double getValue() {
    return this.value;
  }

  /** Sets the value without telling {@code onChange}. */
  public void setValue(double value) {
    this.value = Math.max(0, Math.min(100, value));
    double x = this.left + this.width * this.value / 100;
    // the fill reaches the knob's middle; empty, it is gone
    this.fill.setLength(this.value <= 0 ? 0 : Math.max(TRACK_H, x - this.left));
    this.setPosition(x, this.y);
    this.number.showText(String.format(Locale.ROOT, "%d%%", Math.round(this.value)));
  }

  private boolean over(double mx, double my) {
    return Math.abs(my - this.y) <= 16 && mx >= this.left - 14 && mx <= this.left + this.width + 14;
  }

  /** A press on the track starts a drag; a click shorter than a frame still sets the value. */
  @Override
  public void whenMouseClicked(MouseCode button) {
    if (button == MouseCode.LEFT && this.over(this.getMouseX(), this.getMouseY())) {
      this.dragging = true;
      this.follow(this.getMouseX());
    }
  }

  private void follow(double mx) {
    double v = Math.max(0, Math.min(100, Math.round(100 * (mx - this.left) / this.width)));
    if (v != this.value) {
      this.setValue(v);
      this.onChange.accept(this.value);
    }
  }

  @Override
  public void run() {
    double mx = this.getMouseX(), my = this.getMouseY();
    if (this.dragging) {
      if (this.isMouseDown()) {
        this.follow(mx);
      } else {
        this.dragging = false;
        this.onRelease.run();
      }
    }
    this.setSize(this.dragging || this.over(mx, my) ? 92 : 80);
  }
}
