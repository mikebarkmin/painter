package painter.core;

/**
 * The arena floor as a grid of cells, the truth about what is painted. World coordinates are
 * Scratch's: the origin in the middle, y up. A cell is empty, holds player paint (a {@link Paint}
 * mask, 1 to 7) or rival paint ({@link #ENEMY}). Fresh paint is wet for a while; wet paint can be
 * cleaned by anything, dry paint only by strong cleaners.
 */
public final class PaintGrid {

  public static final byte EMPTY = 0;
  public static final byte ENEMY = 8;

  /** Told about every change, so the screen can follow the grid. */
  public interface Listener {
    /** A cell changed its paint ({@code after} may be EMPTY: cleaned). */
    void changed(int col, int row, byte before, byte after, boolean wet);

    /** A cell's paint dried. */
    void dried(int col, int row, byte value);
  }

  /** What a stroke of paint did. */
  public record Stroke(int covered, int overpainted, int mixed) {
    public int changed() {
      return this.covered + this.overpainted + this.mixed;
    }
  }

  private final int cols, rows;
  private final double cellSize;
  private final byte[] cells;
  private final float[] wet;
  private int playerCells, enemyCells;
  private Listener listener;

  public PaintGrid(int cols, int rows, double cellSize) {
    this.cols = cols;
    this.rows = rows;
    this.cellSize = cellSize;
    this.cells = new byte[cols * rows];
    this.wet = new float[cols * rows];
  }

  public void setListener(Listener listener) {
    this.listener = listener;
  }

  public int cols() {
    return this.cols;
  }

  public int rows() {
    return this.rows;
  }

  public double cellSize() {
    return this.cellSize;
  }

  public double width() {
    return this.cols * this.cellSize;
  }

  public double height() {
    return this.rows * this.cellSize;
  }

  public int col(double x) {
    return (int) Math.floor((x + this.width() / 2) / this.cellSize);
  }

  /** Rows count from the top. */
  public int row(double y) {
    return (int) Math.floor((this.height() / 2 - y) / this.cellSize);
  }

  public double centerX(int col) {
    return (col + 0.5) * this.cellSize - this.width() / 2;
  }

  public double centerY(int row) {
    return this.height() / 2 - (row + 0.5) * this.cellSize;
  }

  public boolean inside(int col, int row) {
    return col >= 0 && row >= 0 && col < this.cols && row < this.rows;
  }

  public byte get(int col, int row) {
    return this.inside(col, row) ? this.cells[row * this.cols + col] : EMPTY;
  }

  /** The cell under a world point. */
  public byte at(double x, double y) {
    return this.get(this.col(x), this.row(y));
  }

  public boolean isWet(int col, int row) {
    return this.inside(col, row) && this.wet[row * this.cols + col] > 0;
  }

  /** The player's colour in a cell, or null when it holds none. */
  public Paint paintAt(int col, int row) {
    byte v = this.get(col, row);
    return v >= 1 && v <= 7 ? Paint.ofMask(v) : null;
  }

  /**
   * Paints a disc in the player's colour. Empty and rival cells take the colour; cells of another
   * of the player's colours mix with it. A changed cell is wet for {@code dryTime} seconds.
   */
  public Stroke paint(double x, double y, double radius, Paint paint, double dryTime) {
    int covered = 0, overpainted = 0, mixed = 0;
    int c0 = this.col(x - radius), c1 = this.col(x + radius);
    int r0 = this.row(y + radius), r1 = this.row(y - radius);
    double r2 = radius * radius;
    for (int row = Math.max(0, r0); row <= Math.min(this.rows - 1, r1); row++) {
      for (int col = Math.max(0, c0); col <= Math.min(this.cols - 1, c1); col++) {
        double dx = this.centerX(col) - x, dy = this.centerY(row) - y;
        if (dx * dx + dy * dy > r2) {
          continue;
        }
        int i = row * this.cols + col;
        byte before = this.cells[i];
        byte after;
        if (before == EMPTY) {
          after = (byte) paint.mask;
          covered++;
        } else if (before == ENEMY) {
          after = (byte) paint.mask;
          overpainted++;
        } else {
          after = (byte) (before | paint.mask);
          if (after == before) {
            continue;
          }
          mixed++;
        }
        this.set(i, col, row, before, after, (float) dryTime);
      }
    }
    return new Stroke(covered, overpainted, mixed);
  }

  /**
   * Paints a disc in the rivals' colour: over empty cells and wet paint, and over dry paint too when
   * {@code overDry}.
   *
   * @return how many cells changed
   */
  public int paintEnemy(double x, double y, double radius, double dryTime, boolean overDry) {
    return this.each(x, y, radius, (i, col, row) -> {
      byte before = this.cells[i];
      if (before == ENEMY || (!overDry && before != EMPTY && this.wet[i] <= 0)) {
        return false;
      }
      this.set(i, col, row, before, ENEMY, (float) dryTime);
      return true;
    });
  }

  /**
   * Cleans a disc: wet paint goes, dry paint too when {@code dryToo}. Each cell resists with
   * probability {@code resist} (thick pigment), decided by {@code luck}, a number per cell from 0 to 1.
   *
   * @return how many cells were cleaned
   */
  public int clean(double x, double y, double radius, boolean dryToo, double resist, java.util.function.DoubleSupplier luck) {
    return this.each(x, y, radius, (i, col, row) -> {
      byte before = this.cells[i];
      if (before == EMPTY || (!dryToo && this.wet[i] <= 0)) {
        return false;
      }
      if (resist > 0 && before != ENEMY && luck.getAsDouble() < resist) {
        return false;
      }
      this.set(i, col, row, before, EMPTY, 0);
      return true;
    });
  }

  /** The cells of a disc that hold {@code value} exactly. */
  public int count(double x, double y, double radius, byte value) {
    return this.each(x, y, radius, (i, col, row) -> this.cells[i] == value);
  }

  private interface CellAction {
    boolean apply(int index, int col, int row);
  }

  private int each(double x, double y, double radius, CellAction action) {
    int n = 0;
    int c0 = Math.max(0, this.col(x - radius)), c1 = Math.min(this.cols - 1, this.col(x + radius));
    int r0 = Math.max(0, this.row(y + radius)), r1 = Math.min(this.rows - 1, this.row(y - radius));
    double r2 = radius * radius;
    for (int row = r0; row <= r1; row++) {
      for (int col = c0; col <= c1; col++) {
        double dx = this.centerX(col) - x, dy = this.centerY(row) - y;
        if (dx * dx + dy * dy <= r2 && action.apply(row * this.cols + col, col, row)) {
          n++;
        }
      }
    }
    return n;
  }

  private void set(int i, int col, int row, byte before, byte after, float wetFor) {
    if (before >= 1 && before <= 7) {
      this.playerCells--;
    } else if (before == ENEMY) {
      this.enemyCells--;
    }
    if (after >= 1 && after <= 7) {
      this.playerCells++;
    } else if (after == ENEMY) {
      this.enemyCells++;
    }
    this.cells[i] = after;
    this.wet[i] = after == EMPTY ? 0 : wetFor;
    if (this.listener != null) {
      this.listener.changed(col, row, before, after, this.wet[i] > 0);
    }
  }

  /** Lets paint dry for {@code seconds}. */
  public void tick(double seconds) {
    float dt = (float) seconds;
    for (int i = 0; i < this.wet.length; i++) {
      if (this.wet[i] > 0) {
        this.wet[i] -= dt;
        if (this.wet[i] <= 0) {
          this.wet[i] = 0;
          if (this.listener != null) {
            this.listener.dried(i % this.cols, i / this.cols, this.cells[i]);
          }
        }
      }
    }
  }

  /** Dries every cell at once, as at the end of a wave. */
  public void dryAll() {
    this.tick(Double.MAX_VALUE / 2);
  }

  public int total() {
    return this.cells.length;
  }

  /** The share of cells holding the player's paint, 0 to 1. */
  public double coverage() {
    return (double) this.playerCells / this.cells.length;
  }

  /** The share of cells holding the rivals' paint. */
  public double enemyShare() {
    return (double) this.enemyCells / this.cells.length;
  }

  public int enemyCells() {
    return this.enemyCells;
  }

  /** The share of cells whose colour contains {@code primary} (mixes count for both, mud for none). */
  public double share(Paint primary) {
    int n = 0;
    for (byte v : this.cells) {
      if (v >= 1 && v <= 7 && Paint.ofMask(v).contains(primary)) {
        n++;
      }
    }
    return (double) n / this.cells.length;
  }

  /**
   * The share of the floor each cell value holds, in one pass: index 0 is bare floor, 1 to 7 the
   * player's colours by mask ({@link Paint#mask}), 8 the rivals' paint.
   */
  public double[] shares() {
    int[] n = new int[9];
    for (byte v : this.cells) {
      n[v]++;
    }
    double[] s = new double[9];
    for (int i = 0; i < 9; i++) {
      s[i] = (double) n[i] / this.cells.length;
    }
    return s;
  }

  /** The share of cells holding exactly {@code paint}. */
  public double shareExact(Paint paint) {
    int n = 0;
    for (byte v : this.cells) {
      if (v == paint.mask) {
        n++;
      }
    }
    return (double) n / this.cells.length;
  }

  /** The covered share of a rectangle of cells, given as fractions of the arena (0 to 1, top left origin). */
  public double coverage(double fx0, double fy0, double fx1, double fy1) {
    int c0 = (int) (fx0 * this.cols), c1 = (int) Math.ceil(fx1 * this.cols);
    int r0 = (int) (fy0 * this.rows), r1 = (int) Math.ceil(fy1 * this.rows);
    int n = 0, all = 0;
    for (int row = r0; row < r1; row++) {
      for (int col = c0; col < c1; col++) {
        all++;
        byte v = this.cells[row * this.cols + col];
        if (v >= 1 && v <= 7) {
          n++;
        }
      }
    }
    return all == 0 ? 0 : (double) n / all;
  }

  /** The colour that covers the most cells, or null on an unpainted floor. */
  public Paint dominant() {
    int[] counts = new int[8];
    for (byte v : this.cells) {
      if (v >= 1 && v <= 7) {
        counts[v]++;
      }
    }
    int best = 0;
    for (int m = 1; m <= 7; m++) {
      if (counts[m] > counts[best]) {
        best = m;
      }
    }
    return best == 0 ? null : Paint.ofMask(best);
  }

  /** A copy of the cells, row by row from the top. */
  public byte[] cells() {
    return this.cells.clone();
  }
}
