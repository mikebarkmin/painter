package painter.game.screens;

import java.util.List;
import org.openpatch.scratch.Window;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;

/** The end of a run: the paintings it left behind, side by side. */
public final class RunOverStage extends ScreenStage {

  public RunOverStage(boolean won) {
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    this.add(new Label(won ? "The exhibition is complete!" : "Run " + Session.runNumber + " is over", 0, 225,
        Look.TEXT_HUGE, won ? Look.GOLD : Look.CANVAS).heading());
    List<Gallery.Painting> paintings = Session.gallery.paintingsOfRun(Session.runNumber);
    this.add(new Label(paintings.size() + (paintings.size() == 1 ? " painting" : " paintings")
        + " went to the gallery", 0, 180, Look.TEXT, Look.CANVAS));
    int perRow = 5;
    double w = 150, h = w * 9 / 16;
    for (int i = 0; i < paintings.size() && i < 20; i++) {
      int row = i / perRow, col = i % perRow;
      int inRow = Math.min(perRow, paintings.size() - row * perRow);
      double x = (col - (inRow - 1) / 2.0) * (w + 36);
      double y = 100 - row * (h + 34);
      new FramedPainting(this, paintings.get(i), x, y, w, h);
    }
    this.add(new Button("New run", -120, -235, 200, 48, () -> Window.getInstance().transitionToStage(
        new CharacterStage(), 0.4)));
    this.add(new Button("Gallery", 120, -235, 200, 48, "button_blue", () -> Window.getInstance()
        .transitionToStage(new GalleryStage(), 0.4)));
    Session.run = null;
  }
}
