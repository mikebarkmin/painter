package painter.game.arena;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.Lang;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.core.WaveSpec;
import painter.game.Look;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** Held Tab pauses the whole arena. Both pictures show the entire floor, independent of the camera. */
final class CopyInspection extends Stage {
  private static final double WIDTH = 352, HEIGHT = 198, OFFSET = 219;

  CopyInspection(WaveSpec wave, PaintGrid grid, Outlines outlines) {
    Panel paper = new Panel("panel", 0, 0, 922, 456);
    paper.setLayer(Layer.FOREGROUND);
    this.add(paper);
    this.add(new Label(wave.template().name(), 0, 188, 30, Look.ENEMY).heading());
    this.add(new Label(Lang.t("end.original"), -OFFSET, 145, 20, Look.INK).heading());
    this.add(new Label(Lang.t("inspect.copy"), OFFSET, 145, 20, Look.INK).heading());
    GuideLayer.original(this, wave.template(), -OFFSET, 0, WIDTH, HEIGHT);
    this.drawCopy(grid);
    outlines.drawCopy(this, OFFSET, WIDTH / grid.width());
    FramedPainting.frame(this, "gold", -OFFSET, 0, WIDTH, HEIGHT);
    FramedPainting.frame(this, "wood", OFFSET, 0, WIDTH, HEIGHT);
    this.add(new Label(Lang.t("inspect.score", Look.progress(wave.score(grid), wave.target()),
        Look.goal(wave.target())), 0, -150, 21, Look.INK).heading());
    this.add(new Label(Lang.t("inspect.resume"), 0, -187, 18, Look.MUTED));
  }

  /** Paint only what is present, including mixes and rival ink. Leave missing paint blank. */
  private void drawCopy(PaintGrid grid) {
    Pen pen = new Pen();
    pen.setLayer(Layer.UI);
    this.add(pen);
    double dx = WIDTH / grid.cols(), dy = HEIGHT / grid.rows();
    pen.setSize(dy + 0.5);
    for (int row = 0; row < grid.rows(); row++) {
      double y = HEIGHT / 2 - (row + 0.5) * dy;
      for (int start = 0; start < grid.cols();) {
        byte value = grid.get(start, row);
        int end = start + 1;
        while (end < grid.cols() && grid.get(end, row) == value) {
          end++;
        }
        pen.setColor(value == PaintGrid.EMPTY ? Look.CANVAS : Look.of(Paint.ofMask(value)));
        pen.setPosition(OFFSET - WIDTH / 2 + start * dx, y);
        pen.down();
        pen.setPosition(OFFSET - WIDTH / 2 + end * dx, y);
        pen.up();
        start = end;
      }
    }
  }

  @Override
  public void run() {
    // The press belonged to the arena, so this menu polls the held key.
    if (!this.isKeyPressed(KeyCode.TAB)) {
      this.close();
    }
  }
}
