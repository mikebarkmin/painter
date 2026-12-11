package painter.game.arena;

import java.util.BitSet;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.game.Look;

/**
 * Shows the {@link PaintGrid} on the screen: every painted cell is a soft round dot on the canvas
 * of the MAIN layer (behind the sprites), slightly lighter while wet. Cleaned cells are wiped with
 * an erasing pen; the painted neighbours are drawn again afterwards, so the edges stay round.
 */
public final class PaintLayer implements PaintGrid.Listener {

  private final PaintGrid grid;
  private final Pen pen = new Pen();
  private final Pen eraser = new Pen();
  private final BitSet cleaned;
  private final BitSet redraw;

  public PaintLayer(Stage stage, PaintGrid grid) {
    this.grid = grid;
    this.cleaned = new BitSet(grid.total());
    this.redraw = new BitSet(grid.total());
    this.pen.setLayer(Layer.MAIN);
    this.pen.setSize(grid.cellSize() * 2.1);
    this.eraser.setLayer(Layer.MAIN);
    this.eraser.setErasing(true);
    this.eraser.setSize(grid.cellSize() * 2.4);
    stage.add(this.pen);
    stage.add(this.eraser);
    grid.setListener(this);
  }

  @Override
  public void changed(int col, int row, byte before, byte after, boolean wet) {
    if (after == PaintGrid.EMPTY) {
      this.cleaned.set(row * this.grid.cols() + col);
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
    if (this.cleaned.isEmpty()) {
      return;
    }
    int cols = this.grid.cols();
    for (int i = this.cleaned.nextSetBit(0); i >= 0; i = this.cleaned.nextSetBit(i + 1)) {
      int col = i % cols, row = i / cols;
      if (this.grid.get(col, row) == PaintGrid.EMPTY) {
        this.dot(this.eraser, this.grid.centerX(col), this.grid.centerY(row));
      }
      for (int dr = -2; dr <= 2; dr++) {
        for (int dc = -2; dc <= 2; dc++) {
          if (this.grid.inside(col + dc, row + dr) && this.grid.get(col + dc, row + dr) != PaintGrid.EMPTY) {
            this.redraw.set((row + dr) * cols + col + dc);
          }
        }
      }
    }
    for (int i = this.redraw.nextSetBit(0); i >= 0; i = this.redraw.nextSetBit(i + 1)) {
      int col = i % cols, row = i / cols;
      this.draw(col, row, this.grid.get(col, row), this.grid.isWet(col, row));
    }
    this.cleaned.clear();
    this.redraw.clear();
  }

  private void draw(int col, int row, byte value, boolean wet) {
    Color base = value == PaintGrid.ENEMY ? Look.ENEMY : Look.of(Paint.ofMask(value));
    // a little variation per cell, so a filled area looks painted rather than flat
    int h = col * 73856093 ^ row * 19349663;
    double shade = 0.96 + ((h >>> 7) & 15) / 15.0 * 0.06;
    Color c = new Color(Math.min(255, base.getRed() * shade), Math.min(255, base.getGreen() * shade),
        Math.min(255, base.getBlue() * shade));
    this.pen.setColor(wet ? Look.lighter(c, 0.3) : c);
    double jx = ((h >>> 3) & 3) - 1.5, jy = ((h >>> 12) & 3) - 1.5;
    this.dot(this.pen, this.grid.centerX(col) + jx * 0.4, this.grid.centerY(row) + jy * 0.4);
  }

  private void dot(Pen p, double x, double y) {
    p.setPosition(x, y);
    p.down();
    p.up();
  }
}
