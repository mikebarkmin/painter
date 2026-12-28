package painter.game.arena;

import java.util.BitSet;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.core.Technique;
import painter.game.Look;

/**
 * Shows the {@link PaintGrid} on the screen: every painted cell is a soft round dot on the canvas
 * of the MAIN layer (behind the sprites), slightly lighter while wet. Cleaned cells are wiped with
 * an erasing pen; the painted neighbours are drawn again afterwards, so the edges stay round.
 *
 * <p>On a boss copy, paint of the colour its region asks for is crisp instead: drawn flat, in
 * full colour even while wet, filling its cell up to the region's exact edge. A blobby dot drawn
 * beside crisp paint is followed by the crisp neighbours again, so blobs never blur those edges.
 */
public final class PaintLayer implements PaintGrid.Listener {

  private final PaintGrid grid;
  private final Pen pen = new Pen();
  private final Pen eraser = new Pen();
  private final BitSet cleaned;
  private final BitSet redraw;
  /** On a boss wave, the finished regions, drawn again where paint touches them. */
  private Outlines outlines;
  /** On a boss wave, the regions' shapes, for crisp paint; and crisp cells to draw again. */
  private RegionShapes shapes;
  private final Pen crisp = new Pen();
  private final BitSet recrisp;
  private final byte[] stains;
  private final Pen stainPen = new Pen();
  private boolean stainless;

  public PaintLayer(Stage stage, PaintGrid grid) {
    this.grid = grid;
    this.cleaned = new BitSet(grid.total());
    this.redraw = new BitSet(grid.total());
    this.recrisp = new BitSet(grid.total());
    this.stains = new byte[grid.total()];
    this.pen.setLayer(Layer.MAIN);
    this.pen.setSize(grid.cellSize() * 2.1);
    this.eraser.setLayer(Layer.MAIN);
    this.eraser.setErasing(true);
    this.eraser.setSize(grid.cellSize() * 2.4);
    this.crisp.setLayer(Layer.MAIN);
    this.crisp.setSize(RegionShapes.STEP + 0.7);
    stage.add(this.pen);
    stage.add(this.eraser);
    this.stainPen.setLayer(Layer.MAIN);
    this.stainPen.setSize(grid.cellSize() * 1.9);
    this.stainPen.setTransparency(80);
    stage.add(this.crisp);
    stage.add(this.stainPen);
    grid.setListener(this);
  }

  void setCopy(Outlines outlines, RegionShapes shapes) {
    this.outlines = outlines;
    this.shapes = shapes;
  }

  /** While true (the painter blotting on purpose), cleaned paint leaves no stain; white leaves none either. */
  void setStainless(boolean stainless) {
    this.stainless = stainless;
  }

  @Override
  public void changed(int col, int row, byte before, byte after, boolean wet) {
    if (after == PaintGrid.EMPTY) {
      int i = row * this.grid.cols() + col;
      this.cleaned.set(i);
      if (before != PaintGrid.EMPTY) {
        this.stains[i] = this.stainless || this.grid.isWhitening() ? PaintGrid.EMPTY : before;
      }
    } else {
      this.draw(col, row, after, wet);
    }
  }

  @Override
  public void dried(int col, int row, byte value) {
    if (value != PaintGrid.EMPTY) {
      this.draw(col, row, value, false);
    }
  }

  /** Wipes the cells cleaned since the last call and mends the paint around them. Once a tick. */
  public void flush() {
    this.wipe();
    // blobs drawn this tick may lie over crisp paint beside them
    for (int i = this.recrisp.nextSetBit(0); i >= 0; i = this.recrisp.nextSetBit(i + 1)) {
      int col = i % this.grid.cols(), row = i / this.grid.cols();
      int region = this.crispRegion(col, row, this.grid.get(col, row));
      if (region >= 0) {
        this.drawCrisp(col, row, region, this.grid.get(col, row));
      }
    }
    this.recrisp.clear();
  }

  private void wipe() {
    if (this.cleaned.isEmpty()) {
      return;
    }
    int cols = this.grid.cols();
    for (int i = this.cleaned.nextSetBit(0); i >= 0; i = this.cleaned.nextSetBit(i + 1)) {
      int col = i % cols, row = i / cols;
      if (this.grid.get(col, row) == PaintGrid.EMPTY) {
        this.dot(this.eraser, this.grid.centerX(col), this.grid.centerY(row));
        if (this.outlines != null) {
          this.outlines.touch(col, row);
        }
      }
      // the paint and the stains around it are mended
      for (int dr = -2; dr <= 2; dr++) {
        for (int dc = -2; dc <= 2; dc++) {
          int j = (row + dr) * cols + col + dc;
          if (this.grid.inside(col + dc, row + dr)
              && (this.grid.get(col + dc, row + dr) != PaintGrid.EMPTY || this.stains[j] != PaintGrid.EMPTY)) {
            this.redraw.set(j);
          }
        }
      }
    }
    for (int i = this.redraw.nextSetBit(0); i >= 0; i = this.redraw.nextSetBit(i + 1)) {
      int col = i % cols, row = i / cols;
      byte value = this.grid.get(col, row);
      if (value == PaintGrid.EMPTY) {
        this.drawStain(col, row);
      } else {
        this.draw(col, row, value, this.grid.isWet(col, row));
      }
    }
    this.cleaned.clear();
    this.redraw.clear();
  }

  private void draw(int col, int row, byte value, boolean wet) {
    int region = this.crispRegion(col, row, value);
    if (region >= 0) {
      this.drawCrisp(col, row, region, value);
      if (this.outlines != null) {
        this.outlines.touch(col, row);
      }
      return;
    }
    if (this.shapes != null) {
      for (int dr = -1; dr <= 1; dr++) {
        for (int dc = -1; dc <= 1; dc++) {
          if (this.crispRegion(col + dc, row + dr, this.grid.get(col + dc, row + dr)) >= 0) {
            this.recrisp.set((row + dr) * this.grid.cols() + col + dc);
          }
        }
      }
    }
    Technique technique = this.grid.techniqueAt(col, row);
    Marks.draw(this.pen, this.grid, col, row, colour(value), wet, technique, this.grid.angleAt(col, row));
    if (this.outlines != null) {
      this.outlines.touch(col, row);
    }
  }

  /** A cell's colour on the floor, in the run's palette. */
  static Color colour(byte value) {
    return Look.of(Paint.ofMask(value));
  }

  /** Where paint was cleaned, a faint stain of it stays, like a ghost of the stroke. */
  private void drawStain(int col, int row) {
    byte was = this.stains[row * this.grid.cols() + col];
    if (was == PaintGrid.EMPTY) {
      return;
    }
    this.stainPen.setColor(colour(was));
    this.dot(this.stainPen, this.grid.centerX(col), this.grid.centerY(row));
  }

  /** The paint each cell held before it was last cleaned, or EMPTY: drawn faintly. */
  byte stainAt(int col, int row) {
    return this.grid.inside(col, row) ? this.stains[row * this.grid.cols() + col] : PaintGrid.EMPTY;
  }

  /** The region whose colour a cell holds, so it is drawn crisp; -1 for blobby paint. */
  private int crispRegion(int col, int row, byte value) {
    if (this.shapes == null || value == PaintGrid.EMPTY) {
      return -1;
    }
    int region = this.grid.regionAt(col, row);
    Paint p = Paint.ofMask(value);
    return region >= 0 && p == this.shapes.paint(region) ? region : -1;
  }

  /** Fills a cell flat, row by row, clipped to its region's exact shape. */
  private void drawCrisp(int col, int row, int region, byte value) {
    double c = this.grid.cellSize(), cx = this.grid.centerX(col), cy = this.grid.centerY(row);
    double left = cx - c / 2, right = cx + c / 2, cap = this.crisp.getSize() / 2;
    this.crisp.setColor(Look.of(Paint.ofMask(value)));
    for (int k = this.shapes.firstRowBelow(cy + c / 2); k < this.shapes.rows() && this.shapes.rowY(k) > cy - c / 2; k++) {
      double y = this.shapes.rowY(k);
      for (double[] s : this.shapes.spans(region, k)) {
        // the pen's round ends must not poke past the region's own edge
        double l = Math.max(left, s[0]), r = Math.min(right, s[1]);
        if (l == s[0]) {
          l += cap;
        }
        if (r == s[1]) {
          r -= cap;
        }
        if (l <= r) {
          this.crisp.setPosition(l, y);
          this.crisp.down();
          this.crisp.setPosition(r, y);
          this.crisp.up();
        }
      }
    }
  }

  private void dot(Pen p, double x, double y) {
    p.setPosition(x, y);
    p.down();
    p.up();
  }
}
