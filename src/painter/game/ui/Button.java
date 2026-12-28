package painter.game.ui;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import painter.game.Art;
import painter.game.Look;

/** A button: a nine-slice sprite with a label. It lights up under the pointer and acts on a click. */
public class Button extends Sprite {

  private final Label label;
  private Runnable action;
  private boolean enabled = true;

  /** @param look "button" (yellow), "button_blue", "button_red" or "button_grey" */
  public Button(String text, double x, double y, double width, double height, String look, Runnable action) {
    this.action = action;
    this.addCostume("normal", Art.ui(look));
    this.addCostume("hover", Art.ui(look + "_hover"));
    this.addCostume("off", Art.ui("button_grey"));
    this.setNineSlice(14, 14, 18, 14);
    this.setWidth(width);
    this.setHeight(height);
    this.setLayer(Layer.UI);
    this.setPosition(x, y);
    this.label = new Label(text, x, y + 3, height < 36 ? 16 : Look.TEXT, Look.INK);
    if (height >= 40 && width >= 160 && !"button_grey".equals(look)) {
      this.label.heading();
    }
  }

  public Button(String text, double x, double y, double width, double height, Runnable action) {
    this(text, x, y, width, height, "button", action);
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
  }

  public Button textSize(double size) {
    this.label.setTextSize(size);
    return this;
  }

  /** Hides or shows the button with its text. */
  public void setShown(boolean shown) {
    if (shown) {
      this.show();
      this.label.show();
    } else {
      this.hide();
      this.label.hide();
    }
  }

  public void setText(String text) {
    this.label.showText(text);
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
    this.switchCostume(enabled ? "normal" : "off");
  }

  public boolean isEnabled() {
    return this.enabled;
  }

  public void setAction(Runnable action) {
    this.action = action;
  }

  @Override
  public void setPosition(double x, double y) {
    super.setPosition(x, y);
    if (this.label != null) {
      this.label.setPosition(x, y + 3);
    }
  }

  @Override
  public void hide() {
    super.hide();
    this.label.hide();
  }

  @Override
  public void show() {
    super.show();
    this.label.show();
  }

  @Override
  public void run() {
    if (this.enabled && this.isVisible()) {
      this.switchCostume(this.isTouchingMousePointer() ? "hover" : "normal");
    }
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button != MouseCode.LEFT) {
      return;
    }
    if (this.enabled && this.isVisible() && this.action != null) {
      painter.game.Sfx.play(this.getStage(), "click", 50);
      this.action.run();
    }
  }
}
