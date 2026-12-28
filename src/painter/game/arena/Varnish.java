package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.game.Look;

/**
 * The unveiling at the end of a wave: the floor is finished as a painting, sweeping down from the
 * top, before its picture is taken for the gallery. Every cell is drawn again with its technique's
 * mark in its dry colour, stains stay faint; then a canvas grain lies over it all.
 */
final class Varnish {

  /** How long the sweep takes, in ticks. */
  private static final int SWEEP = 48;

  private final PaintGrid grid;
  /** On a boss copy, the regions: their crisp paint is finished already and stays as it is. */
  private final RegionShapes shapes;
  private final Outlines outlines;
  private final Pen pen = new Pen(), grain = new Pen();
  private int row, ticks;
  private boolean grained;

  Varnish(Stage stage, PaintGrid grid, RegionShapes shapes, Outlines outlines) {
    this.grid = grid;
    this.shapes = shapes;
    this.outlines = outlines;
    for (Pen p : new Pen[] {this.pen, this.grain}) {
      p.setLayer(Layer.MAIN);
      stage.add(p);
    }
  }

  /** One tick of the unveiling. @return whether it is finished */
  boolean step() {
    this.ticks++;
    if (this.row < this.grid.rows()) {
      int until = Math.min(this.grid.rows(), (int) Math.ceil(this.grid.rows() * (double) this.ticks / SWEEP));
      for (; this.row < until; this.row++) {
        for (int col = 0; col < this.grid.cols(); col++) {
          this.finish(col, this.row);
        }
      }
      if (this.outlines != null) {
        this.outlines.update();
      }
      return false;
    }
    if (!this.grained) {
      this.grained = true;
      this.canvasGrain();
      // The gallery captures the canvas immediately after this step.
      if (this.outlines != null) {
        this.outlines.redraw();
      }
    }
    return true;
  }

  private void finish(int col, int row) {
    byte v = this.grid.get(col, row);
    if (v == PaintGrid.EMPTY) {
      return;
    }
    int region = this.shapes == null ? -1 : this.grid.regionAt(col, row);
    if (region >= 0 && this.shapes.paint(region) == Paint.ofMask(v)) {
      return;
    }
    Marks.draw(this.pen, this.grid, col, row, Look.of(Paint.ofMask(v)), false, this.grid.techniqueAt(col, row),
        this.grid.angleAt(col, row));
    if (this.outlines != null) {
      this.outlines.touch(col, row);
    }
  }

  /** Fine threads across the whole picture, light one way and dark the other, like a canvas. */
  private void canvasGrain() {
    double gap = 3.6, w = this.grid.width(), h = this.grid.height();
    this.grain.setTransparency(90);
    for (double y = h / 2 - gap / 2; y > -h / 2; y -= gap) {
      Marks.line(this.grain, -w / 2, y, w / 2, y, 0.9, Look.WHITE);
    }
    this.grain.setTransparency(94);
    for (double x = -w / 2 + gap / 2; x < w / 2; x += gap) {
      Marks.line(this.grain, x, h / 2, x, -h / 2, 0.9, Look.INK);
    }
  }
}
