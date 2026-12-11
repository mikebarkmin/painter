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
  private final Sprite frame = new Sprite();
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
    double border = Math.max(8, width * 0.07);
    this.frame.addCostume("frame", Art.frame(painting.frame));
    // the frame pictures (192 x 128) have a moulding 18 (plain) to 24 px (ornate) wide: the
    // corners keep 24 px at a scale where 15 px is the border, so the moulding overlaps the
    // picture's edge instead of leaving a gap
    this.frame.setNineSlice(24, 24, 24, 24);
    this.frame.setSize(100 * border / 15);
    this.frame.setWidth(width + 2 * border);
    this.frame.setHeight(height + 2 * border);
    this.frame.setPosition(x, y);
    this.frame.setLayer(Layer.UI);
    this.frame.disableHitbox();
    stage.add(this.picture);
    stage.add(this.frame);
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
