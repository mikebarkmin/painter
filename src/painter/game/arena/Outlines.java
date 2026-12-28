package painter.game.arena;

import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.PaintGrid;
import painter.core.Template;
import painter.game.Bits;
import painter.game.Look;

/**
 * The black lines of a boss copy, in ink on the paint's canvas (the MAIN layer). No paint lands on
 * a line's cells, but blobs beside them may reach over their edge: wherever paint is drawn or
 * wiped near a line, that part of the line is drawn again on top, so the lines always show.
 */
final class Outlines {

  /** The size of a repair block, in cells. */
  private static final double BLOCK = 4;
  private static final double STEP = RegionShapes.STEP;

  private final PaintGrid grid;
  private final RegionShapes shapes;
  private final Pen pen = new Pen();
  private final double w, h;
  /** The template's areas that are lines. */
  private final List<Integer> lines = new ArrayList<>();
  /** Cells within two of a line: paint there may cover its edge. */
  private final boolean[] near;
  /** Blocks of BLOCK × BLOCK cells to draw again at the next update. */
  private final Bits dirty;
  private final int blockCols;
  private boolean drawn;

  Outlines(Stage stage, PaintGrid grid, Template template, RegionShapes shapes) {
    this.grid = grid;
    this.shapes = shapes;
    this.w = grid.width();
    this.h = grid.height();
    List<Template.Area> areas = template.areas();
    for (int k = 0; k < areas.size(); k++) {
      if (areas.get(k).want() == Template.Want.LINE) {
        this.lines.add(k);
      }
    }
    int cols = grid.cols();
    this.near = new boolean[grid.total()];
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < cols; col++) {
        if (!grid.isLine(col, row)) {
          continue;
        }
        for (int dr = -3; dr <= 3; dr++) {
          for (int dc = -3; dc <= 3; dc++) {
            if (grid.inside(col + dc, row + dr)) {
              this.near[(row + dr) * cols + col + dc] = true;
            }
          }
        }
      }
    }
    this.blockCols = (int) Math.ceil(cols / BLOCK);
    int blockRows = (int) Math.ceil(grid.rows() / BLOCK);
    this.dirty = new Bits(this.blockCols * blockRows);
    this.pen.setLayer(Layer.MAIN);
    this.pen.setColor(Look.INK);
    this.pen.setSize(STEP + 0.7);
    stage.add(this.pen);
  }

  /** Paint was drawn or wiped at a cell: near a line, the line is drawn again there. */
  void touch(int col, int row) {
    if (this.grid.inside(col, row) && this.near[row * this.grid.cols() + col]) {
      this.dirty.set((int) (row / BLOCK) * this.blockCols + (int) (col / BLOCK));
    }
  }

  /** Once a tick, after the paint: draws the lines the first time, then mends what paint covered. */
  void update() {
    if (!this.drawn) {
      this.redraw();
      return;
    }
    double cell = this.grid.cellSize(), margin = 3.5 * cell;
    for (int b = this.dirty.nextSetBit(0); b >= 0; b = this.dirty.nextSetBit(b + 1)) {
      double x0 = -this.w / 2 + (b % this.blockCols) * BLOCK * cell - margin;
      double y0 = this.h / 2 - (b / this.blockCols) * BLOCK * cell + margin;
      for (int line : this.lines) {
        this.band(line, y0, y0 - BLOCK * cell - 2 * margin, x0, x0 + BLOCK * cell + 2 * margin);
      }
    }
    this.dirty.clear();
  }

  /** Put all ink back on top after a full-canvas pass, including the final grain. */
  void redraw() {
    this.drawn = true;
    this.dirty.clear();
    for (int line : this.lines) {
      this.band(line, this.h / 2 + 1, -this.h / 2 - 1, -this.w, this.w);
    }
  }

  /** The comparison uses the same visible ink spans as the finished painting. */
  void drawCopy(Stage stage, double cx, double scale) {
    Pen ink = new Pen();
    ink.setLayer(Layer.UI);
    stage.add(ink);
    for (int line : this.lines) {
      for (int k = 0; k < this.shapes.rows(); k++) {
        double y = this.shapes.rowY(k) * scale;
        for (double[] span : this.shapes.spans(line, k)) {
          Marks.line(ink, cx + span[0] * scale, y, cx + span[1] * scale, y, STEP * scale + 0.4, Look.INK);
        }
      }
    }
  }

  /** Draws a line area between two heights (stage y, top first), clipped to x0..x1. */
  private void band(int area, double top, double bottom, double x0, double x1) {
    for (int k = this.shapes.firstRowBelow(top); k < this.shapes.rows() && this.shapes.rowY(k) > bottom; k++) {
      double y = this.shapes.rowY(k);
      for (double[] s : this.shapes.spans(area, k)) {
        double l = Math.max(s[0], x0), r = Math.min(s[1], x1);
        if (l < r) {
          this.pen.setPosition(l, y);
          this.pen.down();
          this.pen.setPosition(r, y);
          this.pen.up();
        }
      }
    }
  }
}
