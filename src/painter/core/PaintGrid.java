package painter.core;

/**
 * The arena floor as a grid of cells, the truth about what is painted. World coordinates are
 * Scratch's: the origin in the middle, y up. A cell is empty, holds player paint (a {@link Paint}
 * mask, 1 to 7). Fresh paint is wet for a while; wet paint can be cleaned by any cleaner, dry
 * paint only by strong ones and by the enemies' white.
 */
public final class PaintGrid {

  public static final byte EMPTY = 0;

  /** Told about every change, so the screen can follow the grid. */
  public interface Listener {
    /** A cell changed its paint ({@code after} may be EMPTY: cleaned). */
    void changed(int col, int row, byte before, byte after, boolean wet);

    /** A cell's paint dried. */
    void dried(int col, int row, byte value);
  }

  /** What a stroke of paint did. */
  /** What a stroke did: bare cells it covered, cells white cleared, painted cells it mixed with. */
  public record Stroke(int covered, int cleared, int mixed) {
    public int changed() {
      return this.covered + this.cleared + this.mixed;
    }
  }

  private final int cols, rows;
  private final double cellSize;
  private final byte[] cells;
  private final float[] wet;
  private final double[] paintedAt;
  /**
   * How each cell's paint was put down, for the picture only: a technique (its ordinal + 1, 0 for
   * none) and a direction (0 to 255 for a full turn). The rules never look at them.
   */
  private final byte[] marks, angles;
  /** The technique and direction of the stroke being painted, while it is painted. */
  private byte strokeMark, strokeAngle;
  private double elapsed;
  private boolean prismatic;

  void setPrismatic(boolean on) {
    this.prismatic = on;
  }

  /** With the palette, mud still looks like mud but retains every constituent colour and effect. */
  public boolean contains(Paint actual, Paint wanted) {
    return actual != null && (actual.contains(wanted) || (this.prismatic && actual == Paint.MUD));
  }

  public boolean hasEffect(byte cell, Paint mix) {
    return cell == mix.mask || (this.prismatic && cell == Paint.MUD.mask);
  }

  public int countEffect(double x, double y, double radius, Paint mix) {
    return this.each(x, y, radius, (i, col, row) -> this.hasEffect(this.cells[i], mix));
  }

  /** Grow one orthogonal cell from each dry edge. Newly painted cells cannot seed this pulse. */
  void grow(double dryTime) {
    byte[] before = this.cells.clone();
    for (int i = 0; i < before.length; i++) {
      if (before[i] == EMPTY || this.wet[i] > 0) {
        continue;
      }
      int col = i % this.cols;
      if (col > 0) {
        this.growInto(i - 1, before[i], dryTime);
      }
      if (col + 1 < this.cols) {
        this.growInto(i + 1, before[i], dryTime);
      }
      if (i >= this.cols) {
        this.growInto(i - this.cols, before[i], dryTime);
      }
      if (i + this.cols < before.length) {
        this.growInto(i + this.cols, before[i], dryTime);
      }
    }
  }

  private void growInto(int i, byte colour, double dryTime) {
    if (this.cells[i] == EMPTY && this.accepts(i, colour, this.focus)) {
      this.paintedAt[i] = this.elapsed;
      this.set(i, i % this.cols, i / this.cols, EMPTY, colour, (float) dryTime);
    }
  }
  private int playerCells;
  private Listener listener;

  /** Cells the player's paint does not land on (stencil tape), or null. */
  private boolean[] masked;
  private Template template;
  private Paint focus;

  void setTemplate(Template template) {
    this.template = template;
    this.focus = null;
    this.lines = null;
    this.regionOf = null;
    if (template != null) {
      this.regionOf = template.regionMap(this);
      this.regionSize = new int[template.areas().size()];
      for (int r : this.regionOf) {
        if (r >= 0) {
          this.regionSize[r]++;
        }
      }
      this.lines = new boolean[this.cells.length];
      for (int i = 0; i < this.cells.length; i++) {
        this.lines[i] = template.wantAt(this, i % this.cols, i / this.cols) == Template.Want.LINE;
      }
      this.regionMask = new byte[this.regionSize.length];
      for (int r = 0; r < this.regionMask.length; r++) {
        Paint p = template.areas().get(r).want().paint;
        this.regionMask[r] = p == null ? EMPTY : (byte) p.mask;
      }
    }
  }

  /**
   * On a boss wave each coloured area of the copy is a region. Once at least this share of a
   * region holds its colour, the region counts as finished (it can be undone again).
   */
  public static final double DONE_AT = 0.85;

  /** Per cell the template area whose region it belongs to, or -1; null outside boss waves. */
  private int[] regionOf, regionSize;
  /** On a boss copy, the cells of its black lines: no paint lands there and nothing cleans them. */
  private boolean[] lines;
  /** True while white paint clears a cell: a listener can tell it from cleaning. */
  private boolean whitening;

  /** Whether the cell changing now is cleared by the painter's white paint, not cleaned by an enemy. */
  public boolean isWhitening() {
    return this.whitening;
  }
  /** Per region the colour it asks for, as a cell value. */
  private byte[] regionMask;
  private double flowClock;

  /**
   * How often fresh paint on a boss copy flows one cell further into its region. Each cell it
   * reaches is a step less wet, so a stroke spreads a few cells and stops as it dries.
   */
  public static final double FLOW_STEP = 0.25;

  /** The region of the copy a cell belongs to (an index into the template's areas), or -1. */
  public int regionAt(int col, int row) {
    return this.regionOf != null && this.inside(col, row) ? this.regionOf[row * this.cols + col] : -1;
  }

  /** Wet paint of a region's colour runs into the empty cells beside it in the same region. */
  private void flow(double seconds) {
    if (this.regionOf == null || seconds > 1) {
      return;
    }
    this.flowClock += seconds;
    if (this.flowClock < FLOW_STEP) {
      return;
    }
    this.flowClock -= FLOW_STEP;
    byte[] before = this.cells.clone();
    float[] wetBefore = this.wet.clone();
    for (int i = 0; i < before.length; i++) {
      int r = this.regionOf[i];
      if (r < 0 || before[i] != this.regionMask[r] || wetBefore[i] <= FLOW_STEP) {
        continue;
      }
      int col = i % this.cols;
      for (int j : new int[] {col > 0 ? i - 1 : -1, col + 1 < this.cols ? i + 1 : -1, i - this.cols, i + this.cols}) {
        if (j >= 0 && j < before.length && this.regionOf[j] == r && before[j] == EMPTY && this.cells[j] == EMPTY) {
          this.paintedAt[j] = this.elapsed;
          this.strokeMark = this.marks[i];
          this.strokeAngle = this.angles[i];
          this.set(j, j % this.cols, j / this.cols, EMPTY, this.regionMask[r], wetBefore[i] - (float) FLOW_STEP);
          this.strokeMark = 0;
          this.strokeAngle = 0;
        }
      }
    }
  }

  private boolean fixed(int i) {
    return this.lines != null && this.lines[i];
  }

  /** Whether a cell lies on a black line of the copy: no paint lands there. */
  public boolean isLine(int col, int row) {
    return this.inside(col, row) && this.fixed(row * this.cols + col);
  }

  /** How many regions the copy has (areas the layout leaves visible). */
  public int regions() {
    int n = 0;
    for (int size : this.regionSize == null ? new int[0] : this.regionSize) {
      n += size > 0 ? 1 : 0;
    }
    return n;
  }

  /**
   * The regions painted at least {@link #DONE_AT} in their colour, as indexes into the template's
   * areas. They may fall back below it when paint is cleaned or painted over.
   */
  public java.util.Set<Integer> finishedRegions() {
    java.util.Set<Integer> done = new java.util.TreeSet<>();
    if (this.regionOf == null) {
      return done;
    }
    int[] right = new int[this.regionSize.length];
    for (int i = 0; i < this.cells.length; i++) {
      int r = this.regionOf[i];
      byte v = this.cells[i];
      if (r >= 0 && v >= 1 && v <= 7 && this.contains(Paint.ofMask(v), this.template.areas().get(r).want().paint)) {
        right[r]++;
      }
    }
    for (int r = 0; r < right.length; r++) {
      if (this.regionSize[r] > 0 && right[r] >= DONE_AT * this.regionSize[r]) {
        done.add(r);
      }
    }
    return done;
  }

  void setFocus(Paint colour) {
    this.focus = this.template == null ? null : colour;
  }

  /** The active boss colour, also captured by projectiles when they leave a tool. */
  public Paint focus() {
    return this.focus;
  }

  private boolean accepts(int i, int colour, Paint limit) {
    if (this.fixed(i) || this.masked != null && this.masked[i]) {
      return false;
    }
    if (limit == null) {
      return true;
    }
    if (colour != limit.mask || this.template == null) {
      return false;
    }
    // focused white keeps to the white of the copy, a focused colour to its shapes
    Template.Want want = this.template.wantAt(this, i % this.cols, i / this.cols);
    return limit == Paint.WHITE ? want == Template.Want.BARE : want.paint == limit;
  }

  public PaintGrid(int cols, int rows, double cellSize) {
    this.cols = cols;
    this.rows = rows;
    this.cellSize = cellSize;
    this.cells = new byte[cols * rows];
    this.wet = new float[cols * rows];
    this.paintedAt = new double[cols * rows];
    this.marks = new byte[cols * rows];
    this.angles = new byte[cols * rows];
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

  /** Seconds since a cell was last painted (a long time for one never painted). */
  public double age(int col, int row) {
    return this.inside(col, row) ? this.elapsed - this.paintedAt[row * this.cols + col] : Double.MAX_VALUE;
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
   * Masks cells, as with stencil tape: the player's paint no longer lands on them.
   * {@code null} takes the tape off.
   */
  public void setMask(boolean[] masked) {
    if (masked != null && masked.length != this.cells.length) {
      throw new IllegalArgumentException("a mask needs one entry per cell");
    }
    this.masked = masked;
  }

  /** Paints over empty cells and mixes with paint already there (white clears it). */
  public Stroke paint(double x, double y, double radius, Paint paint, double dryTime) {
    return this.paint(x, y, radius, paint, dryTime, null);
  }

  /** A focused shot stays clipped after Shift is released. A new selection takes priority. */
  public Stroke paint(double x, double y, double radius, Paint paint, double dryTime, Paint launchFocus) {
    return this.paint(x, y, radius, paint, dryTime, launchFocus, null, 0);
  }

  /**
   * Paints as above and remembers how: with which technique and in which direction (degrees,
   * 0 to the right, counter-clockwise), so the picture can show strokes, bands, speckles and dots.
   */
  public Stroke paint(double x, double y, double radius, Paint paint, double dryTime, Paint launchFocus,
      Technique technique, double angle) {
    this.strokeMark = technique == null ? 0 : (byte) (technique.ordinal() + 1);
    this.strokeAngle = (byte) Math.floorMod(Math.round(angle / 360 * 256), 256);
    try {
      return this.paintDisc(x, y, radius, paint, dryTime, launchFocus);
    } finally {
      this.strokeMark = 0;
      this.strokeAngle = 0;
    }
  }

  /** The technique that last painted a cell, or null (plain paint, or none). */
  public Technique techniqueAt(int col, int row) {
    int m = this.inside(col, row) ? this.marks[row * this.cols + col] : 0;
    return m == 0 ? null : Technique.values()[m - 1];
  }

  /** The direction a cell's paint was put down in, in degrees (0 to the right, counter-clockwise). */
  public double angleAt(int col, int row) {
    return this.inside(col, row) ? (this.angles[row * this.cols + col] & 0xff) * 360.0 / 256 : 0;
  }

  private Stroke paintDisc(double x, double y, double radius, Paint paint, double dryTime, Paint launchFocus) {
    Paint limit = this.focus != null ? this.focus : launchFocus;
    int covered = 0, cleared = 0, mixed = 0;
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
        if (!this.accepts(i, paint.mask, limit)) {
          continue;
        }
        byte before = this.cells[i];
        byte after;
        if (paint == Paint.WHITE) {
          // white leaves the floor bare, whoever's paint was there
          if (before == EMPTY) {
            continue;
          }
          cleared++;
          this.whitening = true;
          this.set(i, col, row, before, EMPTY, 0);
          this.whitening = false;
          continue;
        } else if (before == EMPTY) {
          after = (byte) paint.mask;
          covered++;
        } else {
          // a boss copy takes the new colour as it is: blue over yellow is blue, never green
          after = this.template != null ? (byte) paint.mask : (byte) (before | paint.mask);
          if (after == before) {
            continue;
          }
          mixed++;
        }
        this.paintedAt[i] = this.elapsed;
        this.set(i, col, row, before, after, (float) dryTime);
      }
    }
    return new Stroke(covered, cleared, mixed);
  }

  /**
   * Cleans a disc: wet paint goes, dry paint too when {@code dryToo}. Each cell resists with
   * probability {@code resist} (thick pigment), decided by {@code luck}, a number per cell from 0 to 1.
   *
   * @return how many cells were cleaned
   */
  public int clean(double x, double y, double radius, boolean dryToo, double resist, java.util.function.DoubleSupplier luck) {
    return this.each(x, y, radius, (i, col, row) -> this.cleanCell(i, col, row, dryToo, resist, luck));
  }

  private boolean cleanCell(int i, int col, int row, boolean dryToo, double resist,
      java.util.function.DoubleSupplier luck) {
    byte before = this.cells[i];
    if (before == EMPTY || this.fixed(i) || (!dryToo && this.wet[i] <= 0)) {
      return false;
    }
    if (resist > 0 && luck.getAsDouble() < resist) {
      return false;
    }
    this.set(i, col, row, before, EMPTY, 0);
    return true;
  }

  /** Apply one announced mark, clipping at the floor edge and respecting paint resistance. */
  public void strike(BossAttack.Mark mark, double resist, java.util.function.DoubleSupplier luck) {
    if (mark.effect() == BossAttack.Effect.ERASE) {
      this.clean(mark.x(), mark.y(), mark.width() / 2, true, resist, luck);
      return;
    }
    int left = Math.max(0, this.col(mark.x() - mark.width() / 2));
    int right = Math.min(this.cols - 1, this.col(mark.x() + mark.width() / 2));
    int top = Math.max(0, this.row(mark.y() + mark.height() / 2));
    int bottom = Math.min(this.rows - 1, this.row(mark.y() - mark.height() / 2));
    for (int row = top; row <= bottom; row++) {
      for (int col = left; col <= right; col++) {
        if (!mark.covers(this.centerX(col), this.centerY(row))) {
          continue;
        }
        int i = row * this.cols + col;
        // a wash lifts wet paint, a white stamp wet and dry
        this.cleanCell(i, col, row, mark.effect() == BossAttack.Effect.WHITE, resist, luck);
      }
    }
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
    }
    if (after >= 1 && after <= 7) {
      this.playerCells++;
    }
    this.cells[i] = after;
    this.wet[i] = after == EMPTY ? 0 : wetFor;
    if (after >= 1 && after <= 7) {
      this.marks[i] = this.strokeMark;
      this.angles[i] = this.strokeAngle;
    } else {
      this.marks[i] = 0;
    }
    if (this.listener != null) {
      this.listener.changed(col, row, before, after, this.wet[i] > 0);
    }
  }

  /** Lets paint dry for {@code seconds}; on a boss copy, fresh paint also flows within its region. */
  public void tick(double seconds) {
    this.flow(seconds);
    this.elapsed += seconds;
    for (int i = 0; i < this.wet.length; i++) {
      this.dryCell(i, seconds);
    }
  }

  private void dryCell(int i, double seconds) {
    if (this.wet[i] > 0) {
      this.wet[i] -= (float) seconds;
      if (this.wet[i] <= 0) {
        this.wet[i] = 0;
        if (this.listener != null) {
          this.listener.dried(i % this.cols, i / this.cols, this.cells[i]);
        }
      }
    }
  }

  void fan(double x, double y, double radius, double seconds) {
    this.each(x, y, radius, (i, col, row) -> {
      this.dryCell(i, seconds);
      return true;
    });
  }

  int blot(double x, double y, double radius) {
    return this.each(x, y, radius, (i, col, row) -> {
      if (this.fixed(i) || this.wet[i] <= 0 || this.elapsed - this.paintedAt[i] > 1) {
        return false;
      }
      this.set(i, col, row, this.cells[i], EMPTY, 0);
      return true;
    });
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

  /** The share of cells whose colour contains {@code primary} (mixes count for both, prismatic mud for all). */
  public double share(Paint primary) {
    int n = 0;
    for (byte v : this.cells) {
      if (v >= 1 && v <= 7 && this.contains(Paint.ofMask(v), primary)) {
        n++;
      }
    }
    return (double) n / this.cells.length;
  }

  /**
   * The share of the floor each cell value holds, in one pass: index 0 is bare floor, 1 to 7 the
   * player's colours by mask ({@link Paint#mask}).
   */
  public double[] shares() {
    int[] n = new int[8];
    for (byte v : this.cells) {
      n[v]++;
    }
    double[] s = new double[8];
    for (int i = 0; i < 8; i++) {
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
