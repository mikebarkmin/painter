package painter.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A masterpiece to copy on a boss wave, as a paint-by-numbers layout: rectangles and ovals in
 * fractions of the arena (0 to 1, origin top left), each asking for a primary colour, for bare
 * floor, or being a line that does not count. Later areas lie on top of earlier ones.
 */
public final class Template {

  /** What a rectangle of the layout asks for. */
  public enum Want {
    RED(Paint.RED), BLUE(Paint.BLUE), YELLOW(Paint.YELLOW), BARE(null), LINE(null);

    public final Paint paint;

    Want(Paint paint) {
      this.paint = paint;
    }
  }

  /** A rectangle, or the oval inside it when {@code round}. */
  public record Area(double x0, double y0, double x1, double y1, Want want, boolean round) {

    public Area(double x0, double y0, double x1, double y1, Want want) {
      this(x0, y0, x1, y1, want, false);
    }

    /** An oval around (cx, cy), {@code rx} and {@code ry} the half widths in fractions. */
    public static Area oval(double cx, double cy, double rx, double ry, Want want) {
      return new Area(cx - rx, cy - ry, cx + rx, cy + ry, want, true);
    }

    public boolean contains(double fx, double fy) {
      if (fx < this.x0 || fx >= this.x1 || fy < this.y0 || fy >= this.y1) {
        return false;
      }
      if (!this.round) {
        return true;
      }
      double rx = (this.x1 - this.x0) / 2, ry = (this.y1 - this.y0) / 2;
      double dx = (fx - this.x0 - rx) / rx, dy = (fy - this.y0 - ry) / ry;
      return dx * dx + dy * dy <= 1;
    }
  }

  /** Ovals that look round on the 16:9 arena: a height in fractions for a width. */
  private static final double TALL = 16.0 / 9;

  private final String id;
  private final List<Area> areas;

  /** @param id the masterpiece's name is the text template.{id} */
  public Template(String id, List<Area> areas) {
    this.id = id;
    this.areas = List.copyOf(areas);
  }

  public String id() {
    return this.id;
  }

  /** The masterpiece's name in the player's language. */
  public String name() {
    return Lang.t("template." + this.id);
  }

  public List<Area> areas() {
    return this.areas;
  }

  /** How thick an outline is, in cells of the arena's grid (160 by 90). */
  static final double OUTLINE = 1.6;

  /**
   * The layout with a black outline round every shape: under each area lies a line of its shape,
   * a little bigger, so a ring of it shows wherever the shape meets anything else. Lines are not
   * outlined; an outline beyond the arena's edge does not show.
   */
  public Template outlined() {
    double tx = OUTLINE / 160, ty = OUTLINE / 90;
    List<Area> out = new ArrayList<>();
    for (Area a : this.areas) {
      if (a.want != Want.LINE) {
        out.add(new Area(a.x0 - tx, a.y0 - ty, a.x1 + tx, a.y1 + ty, Want.LINE, a.round));
      }
      out.add(a);
    }
    return new Template(this.id, out);
  }

  /** The colours the copy needs, in the order red, blue, yellow: a copy in fewer cannot be right. */
  public List<Paint> colours() {
    List<Paint> need = new ArrayList<>();
    for (Paint p : Paint.PRIMARIES) {
      if (this.areas.stream().anyMatch(a -> a.want().paint == p)) {
        need.add(p);
      }
    }
    return need;
  }

  /** What the layout wants at a cell of the grid. */
  public Want wantAt(PaintGrid grid, int col, int row) {
    return this.wantAt((col + 0.5) / grid.cols(), (row + 0.5) / grid.rows());
  }

  /**
   * Whether a cell is a mistake: paint of the player's on floor that should stay white, or paint
   * without the colour the copy wants there. Unpainted cells are missing, not wrong.
   */
  public boolean isWrong(PaintGrid grid, int col, int row) {
    Want want = this.wantAt(grid, col, row);
    Paint p = grid.paintAt(col, row);
    if (p == null || want == Want.LINE) {
      return false;
    }
    return want == Want.BARE || !grid.contains(p, want.paint);
  }

  /** The cells that should stay white, as a mask for stencil tape. */
  public boolean[] bareMask(PaintGrid grid) {
    boolean[] mask = new boolean[grid.cols() * grid.rows()];
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < grid.cols(); col++) {
        mask[row * grid.cols() + col] = this.wantAt(grid, col, row) == Want.BARE;
      }
    }
    return mask;
  }

  /**
   * The region of each cell: the index of the topmost area over it when that area asks for a
   * colour, otherwise -1 (white floor and lines belong to no region).
   */
  public int[] regionMap(PaintGrid grid) {
    int[] map = new int[grid.cols() * grid.rows()];
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < grid.cols(); col++) {
        double fx = (col + 0.5) / grid.cols(), fy = (row + 0.5) / grid.rows();
        int top = -1;
        for (int k = 0; k < this.areas.size(); k++) {
          if (this.areas.get(k).contains(fx, fy)) {
            top = k;
          }
        }
        map[row * grid.cols() + col] = top >= 0 && this.areas.get(top).want.paint != null ? top : -1;
      }
    }
    return map;
  }

  /** What the layout wants at a point of the arena (fractions), BARE where nothing is laid. */
  public Want wantAt(double fx, double fy) {
    Want want = Want.BARE;
    for (Area a : this.areas) {
      if (a.contains(fx, fy)) {
        want = a.want;
      }
    }
    return want;
  }

  /** Keep the shapes and white space, but use the Purist's ink throughout. */
  public Template monochrome(Paint ink) {
    Want colour = Want.valueOf(ink.name());
    return new Template(this.id, this.areas.stream().map(a -> a.want.paint == null ? a
        : new Area(a.x0, a.y0, a.x1, a.y1, colour, a.round)).toList());
  }

  /**
   * White is worth a quarter on every boss. Split 40 points equally among the requested
   * colours and give the last 35 for the least complete colour. A large sea can no longer
   * pay for skipping the dots. Lines never count.
   */
  public double accuracy(PaintGrid grid) {
    return this.progress(grid).score();
  }

  /** The HUD and the final grade use the same pass over the painting. */
  public record Progress(double score, double clean, java.util.Map<Paint, Double> colours, int wrong) {
    /** Don't single out a colour when two are effectively tied on the HUD. */
    public Paint weakest() {
      Paint weakest = null;
      long low = 101, second = 101;
      for (var entry : colours.entrySet()) {
        long share = Math.round(entry.getValue() * 100);
        if (share < low) {
          second = low;
          low = share;
          weakest = entry.getKey();
        } else {
          second = Math.min(second, share);
        }
      }
      return second <= 100 && low < second ? weakest : null;
    }
  }

  public Progress progress(PaintGrid grid) {
    int wrong = 0;
    var shares = new java.util.EnumMap<Paint, Double>(Paint.class);
    int[] total = new int[Want.values().length], right = new int[total.length];
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < grid.cols(); col++) {
        Want want = this.wantAt(grid, col, row);
        if (want == Want.LINE) {
          continue;
        }
        total[want.ordinal()]++;
        Paint p = grid.paintAt(col, row);
        if (want == Want.BARE ? p == null : grid.contains(p, want.paint)) {
          right[want.ordinal()]++;
        } else if (p != null) {
          wrong++;
        }
      }
    }
    int white = Want.BARE.ordinal();
    double clean = total[white] == 0 ? 0 : (double) right[white] / total[white];
    double sum = 0, least = 1;
    int colours = 0;
    for (Want w : Want.values()) {
      if (w.paint != null && total[w.ordinal()] > 0) {
        double fraction = (double) right[w.ordinal()] / total[w.ordinal()];
        shares.put(w.paint, fraction);
        sum += fraction;
        least = Math.min(least, fraction);
        colours++;
      }
    }
    if (colours == 0) {
      return new Progress(clean, clean, java.util.Map.of(), wrong);
    }
    double painted = 0.40 * (sum / colours) + 0.35 * least;
    double score = total[white] == 0 ? painted / 0.75 : 0.25 * clean + painted;
    return new Progress(score, total[white] == 0 ? 1 : clean, java.util.Collections.unmodifiableMap(shares), wrong);
  }

  /** Boss 1: big flat blocks of primary colour between thick black lines. */
  public static Template gridMaster() {
    List<Area> a = new ArrayList<>();
    a.add(new Area(0.00, 0.00, 0.30, 0.62, Want.RED));
    a.add(new Area(0.30, 0.00, 0.72, 0.38, Want.BARE));
    a.add(new Area(0.72, 0.00, 1.00, 0.38, Want.YELLOW));
    a.add(new Area(0.30, 0.38, 0.72, 1.00, Want.BLUE));
    a.add(new Area(0.72, 0.38, 1.00, 1.00, Want.BARE));
    a.add(new Area(0.00, 0.62, 0.30, 1.00, Want.YELLOW));
    double t = 0.025;
    for (double x : new double[] {0.30, 0.72}) {
      a.add(new Area(x - t / 2, 0, x + t / 2, 1, Want.LINE));
    }
    for (double y : new double[] {0.38, 0.62}) {
      a.add(new Area(0, y - t, 1, y + t, Want.LINE));
    }
    return new Template("grid_master", a);
  }

  /** Boss 2: a red sun, yellow dots in the sky and a blue sea below. */
  public static Template dotQueen() {
    List<Area> a = new ArrayList<>();
    a.add(new Area(0.00, 0.72, 1.00, 1.00, Want.BLUE));
    a.add(Area.oval(0.26, 0.34, 0.16, 0.16 * TALL, Want.RED));
    for (double[] d : new double[][] {{0.60, 0.22}, {0.82, 0.36}, {0.62, 0.54}, {0.86, 0.12}}) {
      a.add(Area.oval(d[0], d[1], 0.07, 0.07 * TALL, Want.YELLOW));
    }
    return new Template("dot_queen", a);
  }

  /** Boss 3: a sunset in bands, yellow sky over red, the horizon, the blue sea. */
  public static Template smudger() {
    List<Area> a = new ArrayList<>();
    a.add(new Area(0, 0.00, 1, 0.25, Want.YELLOW));
    a.add(new Area(0, 0.25, 1, 0.45, Want.RED));
    a.add(new Area(0, 0.55, 1, 0.80, Want.BLUE));
    a.add(new Area(0, 0.488, 1, 0.512, Want.LINE));
    return new Template("smudger", a);
  }

  /** A block-print castle with twin towers and a white arch. */
  public static Template stampBaron() {
    List<Area> a = new ArrayList<>();
    a.add(new Area(0, 0.80, 1, 1, Want.BLUE));
    a.add(new Area(0.25, 0.38, 0.75, 0.80, Want.YELLOW));
    for (double x : new double[] {0.06, 0.72}) {
      a.add(new Area(x, 0.15, x + 0.22, 0.80, Want.RED));
      a.add(new Area(x - 0.03, 0.07, x + 0.25, 0.22, Want.BLUE));
      a.add(new Area(x + 0.07, 0.32, x + 0.15, 0.49, Want.YELLOW));
    }
    a.add(Area.oval(0.50, 0.64, 0.09, 0.16, Want.BARE));
    a.add(new Area(0.41, 0.64, 0.59, 0.80, Want.BARE));
    return new Template("stamp_baron", a);
  }

  /** A striped lighthouse, the setting sun and open water. */
  public static Template tideKeeper() {
    return new Template("tide_keeper", List.of(
        new Area(0, 0.69, 1, 1, Want.BLUE),
        Area.oval(0.73, 0.37, 0.165, 0.165 * TALL, Want.YELLOW),
        new Area(0.12, 0.25, 0.38, 0.84, Want.RED),
        new Area(0.12, 0.45, 0.38, 0.60, Want.BARE),
        new Area(0.16, 0.10, 0.34, 0.25, Want.YELLOW),
        new Area(0.09, 0.04, 0.41, 0.13, Want.RED),
        new Area(0.06, 0.78, 0.44, 0.88, Want.RED)));
  }

  /** A flower with six round petals and a gold centre between blue leaves. */
  public static Template bloomThief() {
    List<Area> a = new ArrayList<>();
    for (double x : new double[] {0.12, 0.88}) {
      a.add(Area.oval(x, 0.50, 0.11, 0.35, Want.BLUE));
    }
    for (int i = 0; i < 6; i++) {
      double angle = i * Math.PI / 3;
      a.add(Area.oval(0.5 + 0.18 * Math.cos(angle), 0.5 + 0.18 * TALL * Math.sin(angle),
          0.105, 0.105 * TALL, Want.RED));
    }
    a.add(Area.oval(0.50, 0.50, 0.125, 0.125 * TALL, Want.YELLOW));
    return new Template("bloom_thief", a);
  }

  /** Boss 4: a target, rings of blue, yellow and red, with red corners. */
  public static Template critic() {
    List<Area> a = new ArrayList<>();
    a.add(new Area(0.00, 0.00, 0.13, 0.22, Want.RED));
    a.add(new Area(0.87, 0.78, 1.00, 1.00, Want.RED));
    a.add(Area.oval(0.5, 0.5, 0.31, 0.5, Want.BLUE));
    a.add(Area.oval(0.5, 0.5, 0.2, 0.2 * TALL, Want.YELLOW));
    a.add(Area.oval(0.5, 0.5, 0.09, 0.09 * TALL, Want.RED));
    return new Template("critic", a);
  }
}
