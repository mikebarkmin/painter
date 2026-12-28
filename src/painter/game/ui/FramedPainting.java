package painter.game.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import painter.game.Art;
import painter.game.Gallery;

/** A painting from the gallery in its frame: the picture, stretched, and a nine-slice frame on top. */
public final class FramedPainting {

  private final Sprite picture = new Sprite();
  private final Sprite frame;
  private final double x, y, width, height;

  /** {@code width} and {@code height} are the picture's; the frame goes around it. */
  public FramedPainting(Stage stage, Gallery.Painting painting, double x, double y, double width, double height) {
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
    if (painting.file != null && !painting.file.isEmpty() && Files.exists(Path.of(painting.file))) {
      this.picture.addCostume("painting", painting.file);
    } else {
      this.picture.addCostume("empty", Art.ui("white"));
    }
    this.picture.setWidth(width);
    this.picture.setHeight(height);
    this.picture.setPosition(x, y);
    this.picture.setLayer(Layer.UI);
    stage.add(this.picture);
    this.frame = frame(stage, painting.frame, x, y, width, height);
  }

  /**
   * A frame alone, around a picture of {@code width} by {@code height} at x, y: for a picture drawn
   * some other way, as with a pen on the UI layer (a layer's drawing lies under its sprites).
   */
  public static Sprite frame(Stage stage, String frameId, double x, double y, double width, double height) {
    Sprite frame = new Sprite();
    double border = Math.max(8, width * 0.07);
    frame.addCostume("frame", Art.frame(frameId));
    // the frame pictures (768 x 512) have a moulding 71 (plain) to 97 px (ornate) wide: the
    // corners keep 96 px at a scale where 60 px is the border, so the moulding overlaps the
    // picture's edge instead of leaving a gap; drawn smaller than built, so it stays sharp
    frame.setNineSlice(96, 96, 96, 96);
    frame.setSize(100 * border / 60);
    frame.setWidth(width + 2 * border);
    frame.setHeight(height + 2 * border);
    frame.setPosition(x, y);
    frame.setLayer(Layer.UI);
    frame.disableHitbox();
    stage.add(frame);
    return frame;
  }

  /** Whether the mouse pointer is over the painting. */
  public boolean isHovered() {
    return this.picture.isTouchingMousePointer();
  }

  public Sprite picture() {
    return this.picture;
  }

  public double x() {
    return this.x;
  }

  public double y() {
    return this.y;
  }

  public double width() {
    return this.width;
  }

  public double height() {
    return this.height;
  }
}
