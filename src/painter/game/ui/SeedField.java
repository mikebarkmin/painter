package painter.game.ui;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.MouseCode;
import painter.core.Lang;
import painter.game.Clipboard;
import painter.game.Look;
import painter.game.Session;

/**
 * The seed for the next run, typed in or pasted (Ctrl+V): a seed code, or any word. Empty means a
 * random run. A click starts typing; Enter, Escape or a click elsewhere ends it. What is typed is
 * kept in {@link Session#seedText}.
 */
public final class SeedField extends Panel {

  /** At most this many characters. */
  private static final int MAX = 24;

  private final Label label;
  private boolean editing;
  private int ticks;

  public SeedField(double x, double y, double width, double height) {
    super("panel", x, y, width, height);
    this.enableHitbox();
    this.label = new Label("", x, y + 2, 16, Look.INK);
    this.refresh();
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button != MouseCode.LEFT) {
      return;
    }
    if (!this.editing) {
      this.editing = true;
      this.ticks = 0;
      painter.game.Sfx.play(this.getStage(), "click", 50);
      this.refresh();
    }
  }

  @Override
  public void whenMouseClicked(MouseCode button) {
    if (this.editing && !this.isTouchingMousePointer()) {
      this.editing = false;
      this.refresh();
    }
  }

  @Override
  public void whenCharacterTyped(String character) {
    if (!this.editing || character.codePointAt(0) < 32 || this.isKeyPressed(KeyCode.CTRL)) {
      return;
    }
    this.set(Session.seedText + character);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.V && this.isKeyPressed(KeyCode.CTRL)) {
      // pasting works without clicking first
      this.set(Clipboard.paste().strip());
      return;
    }
    if (!this.editing) {
      return;
    }
    String text = Session.seedText;
    if (key == KeyCode.BACKSPACE && !text.isEmpty()) {
      this.set(text.substring(0, text.offsetByCodePoints(text.length(), -1)));
    } else if (key == KeyCode.ENTER || key == KeyCode.ESCAPE) {
      this.editing = false;
      this.refresh();
    }
  }

  private void set(String text) {
    String clean = text.replaceAll("\\p{Cntrl}", "");
    Session.seedText = clean.codePointCount(0, clean.length()) > MAX
        ? clean.substring(0, clean.offsetByCodePoints(0, MAX)) : clean;
    this.ticks = 0;
    this.refresh();
  }

  @Override
  public void run() {
    if (this.editing && ++this.ticks % 30 == 0) {
      this.refresh();
    }
  }

  private void refresh() {
    String text = Session.seedText;
    if (this.editing) {
      boolean caret = this.ticks / 30 % 2 == 0;
      this.label.showText(text + (caret ? "|" : " "));
      this.label.setTextColor(Look.INK);
    } else if (text.isEmpty()) {
      this.label.showText(Lang.t("seed.random"));
      this.label.setTextColor(Look.MUTED);
    } else {
      this.label.showText(text);
      this.label.setTextColor(Look.INK);
    }
  }
}
