package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Sprite;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.core.Template;
import painter.game.Art;
import painter.game.Look;

/** Quiet floor guidance. The foreground pen is below attack warnings and never touches the paint. */
final class CopyCheck {
  private final ArenaStage arena;
  private final PaintGrid grid;
  private final Pen floor = new Pen();
  private final Sprite eraser = new Sprite();
  private final Template.Want[] wants;
  private final boolean[] missing, wrong;
  private Paint selected;
  private int ticks;

  CopyCheck(ArenaStage arena, PaintGrid grid, Template template) {
    this.arena = arena;
    this.grid = grid;
    this.wants = new Template.Want[grid.total()];
    this.missing = new boolean[grid.total()];
    this.wrong = new boolean[grid.total()];
    for (int i = 0; i < this.wants.length; i++) {
      this.wants[i] = template.wantAt(grid, i % grid.cols(), i / grid.cols());
    }
    this.floor.setLayer(Layer.FOREGROUND);
    arena.add(this.floor);
    // a white splat where paint spilled onto the white: load white and paint over it
    this.eraser.addCostume("splat", Art.ui("splat"));
    this.eraser.setTint(Look.WHITE);
    this.eraser.setLayer(Layer.FOREGROUND);
    this.eraser.setSize(42);
    this.eraser.disableHitbox();
    this.eraser.hide();
    arena.add(this.eraser);
  }

  void update() {
    Paint pick = this.arena.picked();
    if (this.ticks++ % 6 != 0 && pick == this.selected) {
      return;
    }
    this.selected = pick;
    this.erase();
    int cols = this.grid.cols();
    int longest = 0, spill = -1;
    for (int row = 0; row < this.grid.rows(); row++) {
      int dirty = 0;
      for (int col = 0; col < cols; col++) {
        int i = row * cols + col;
        Template.Want want = this.wants[i];
        Paint actual = this.grid.paintAt(col, row);
        boolean needsPaint = want.paint != null && !this.grid.contains(actual, want.paint);
        this.missing[i] = needsPaint && want.paint == pick;
        this.wrong[i] = actual != null && (needsPaint || want == Template.Want.BARE);
        // Mark just one substantial spill, even on a badly smudged canvas.
        dirty = want == Template.Want.BARE && actual != null ? dirty + 1 : 0;
        if (dirty > longest) {
          longest = dirty;
          spill = i - dirty / 2;
        }
      }
    }
    this.stripes();
    if (pick != null) {
      this.floor.setColor(pick == Paint.YELLOW ? Look.rgb(0xc3830d) : Look.of(pick));
      this.floor.setSize(2);
      this.floor.setTransparency(44 + 12 * Math.sin(this.arena.time() * 2.8));
      this.edges(false);
      this.edges(true);
    }
    if (longest >= 4 && this.arena.selectedColour() != Paint.WHITE) {
      this.eraser.setPosition(this.grid.centerX(spill % cols), this.grid.centerY(spill / cols));
      this.eraser.show();
    }
  }

  /** Trace each boundary in runs, skipping edges shared by two unfinished cells. */
  private void edges(boolean vertical) {
    int across = vertical ? this.grid.rows() : this.grid.cols();
    int depth = vertical ? this.grid.cols() : this.grid.rows();
    double cell = this.grid.cellSize();
    for (int d = 0; d <= depth; d++) {
      int start = -1;
      for (int a = 0; a <= across; a++) {
        int i = vertical ? a * depth + d : d * across + a;
        boolean edge = a < across && ((d > 0 && this.missing[i - (vertical ? 1 : across)])
            != (d < depth && this.missing[i]));
        if (edge && start < 0) {
          start = a;
        } else if (!edge && start >= 0) {
          double x = -this.grid.width() / 2, y = this.grid.height() / 2;
          if (vertical) {
            this.line(x + d * cell, y - start * cell, x + d * cell, y - a * cell);
          } else {
            this.line(x + start * cell, y - d * cell, x + a * cell, y - d * cell);
          }
          start = -1;
        }
      }
    }
  }

  private void stripes() {
    this.floor.setColor(Look.INK);
    this.floor.setSize(2.5);
    this.floor.setTransparency(47);
    int cols = this.grid.cols(), rows = this.grid.rows();
    double half = this.grid.cellSize() / 2;
    for (int diagonal = 0; diagonal < rows + cols - 1; diagonal += 2) {
      int start = -1;
      for (int y = Math.max(0, diagonal - cols + 1); y <= Math.min(rows, diagonal + 1); y++) {
        int x = diagonal - y;
        if (x >= 0 && y < rows && this.wrong[y * cols + x]) {
          if (start < 0) {
            start = y;
          }
        } else if (start >= 0) {
          this.line(this.grid.centerX(diagonal - start) + half, this.grid.centerY(start) + half,
              this.grid.centerX(x + 1) - half, this.grid.centerY(y - 1) - half);
          start = -1;
        }
      }
    }
  }

  private void line(double x0, double y0, double x1, double y1) {
    this.floor.setPosition(x0, y0);
    this.floor.down();
    this.floor.setPosition(x1, y1);
    this.floor.up();
  }

  void erase() {
    this.floor.eraseAll();
    this.eraser.hide();
  }
}
