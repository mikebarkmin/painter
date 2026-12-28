package painter.game.ui;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;

/**
 * A painting's title on its plaque, with a pencil: a click lets the player type a new one. Enter or
 * a click elsewhere keeps it, Escape goes back to the old one.
 */
public final class TitleField extends Panel {

  /** At most this many characters in a title. */
  public static final int MAX = 40;
  /** The field being typed into, if any: only one at a time. */
  private static TitleField editing;

  private final Gallery.Painting painting;
  private final Label label;
  private final Sprite pencil = new Sprite();
  private final int shown;
  private final StringBuilder typed = new StringBuilder();
  private int ticks;

  /**
   * @param shown the most characters shown while not typing; a longer title ends in "..."
   */
  public TitleField(Gallery.Painting painting, double x, double y, double width, double height, double textSize,
      int shown) {
    super("panel", x, y, width, height);
    this.enableHitbox();
    this.painting = painting;
    this.shown = shown;
    this.label = new Label("", x - 8, y + 2, textSize, Look.INK);
    this.pencil.addCostume("pencil", Art.ui("pencil"));
    this.pencil.setSize(Math.min(100, height * 3.2));
    this.pencil.setPosition(x + width / 2 - height * 0.42 - 2, y + 1);
    this.pencil.setLayer(Layer.UI);
    this.pencil.disableHitbox();
    this.refresh();
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
    this.getStage().add(this.pencil);
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
    this.pencil.remove();
    if (editing == this) {
      editing = null;
    }
  }

  @Override
  public void whenClicked(MouseCode button) {
    if (button != MouseCode.LEFT) {
      return;
    }
    if (editing == this) {
      return;
    }
    if (editing != null) {
      editing.finish(true);
    }
    editing = this;
    this.typed.setLength(0);
    this.typed.append(this.painting.title);
    this.ticks = 0;
    painter.game.Sfx.play(this.getStage(), "click", 50);
    this.refresh();
  }

  @Override
  public void whenMouseClicked(MouseCode button) {
    if (editing == this && !this.isTouchingMousePointer()) {
      this.finish(true);
    }
  }

  @Override
  public void whenCharacterTyped(String character) {
    if (editing != this || character.codePointAt(0) < 32 || this.typed.codePointCount(0, this.typed.length()) >= MAX) {
      return;
    }
    this.typed.append(character);
    this.ticks = 0;
    this.refresh();
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (editing != this) {
      return;
    }
    if (key == KeyCode.BACKSPACE && this.typed.length() > 0) {
      this.typed.setLength(this.typed.offsetByCodePoints(this.typed.length(), -1));
      this.ticks = 0;
      this.refresh();
    } else if (key == KeyCode.ENTER) {
      this.finish(true);
    } else if (key == KeyCode.ESCAPE) {
      this.finish(false);
    }
  }

  /** Ends typing: keeps what was typed (unless it is blank) or goes back to the old title. */
  private void finish(boolean keep) {
    String title = this.typed.toString().strip();
    if (keep && !title.isEmpty() && !title.equals(this.painting.title)) {
      Session.gallery.rename(this.painting, title);
    }
    editing = null;
    this.refresh();
  }

  @Override
  public void run() {
    if (editing == this && ++this.ticks % 30 == 0) {
      this.refresh(); // the caret blinks
    }
  }

  private void refresh() {
    boolean typing = editing == this;
    String text = typing ? this.typed + ((this.ticks / 30) % 2 == 0 ? "|" : " ") : shorten(this.painting.title, this.shown);
    if (typing && text.length() > this.shown + 1) {
      text = "..." + text.substring(text.length() - this.shown + 2); // the end, where the typing is
    }
    this.label.showText(text);
    this.pencil.setTransparency(typing ? 100 : 0);
    this.setTint(typing ? new Color(255, 250, 210) : new Color(255, 255, 255));
  }

  private static String shorten(String s, int n) {
    return s.length() <= n ? s : s.substring(0, n - 1) + "...";
  }
}
