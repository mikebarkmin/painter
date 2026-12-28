package painter.game.arena;

import java.util.ArrayList;
import java.util.List;
import painter.core.PaintGrid;
import painter.core.Template;

/**
 * The exact shapes of a boss copy's regions, as rows of stage pixels: for each row, the stretches
 * a region shows (its area minus every area laid over it). Crisp paint and the finished regions
 * are drawn row by row from these, so their edges follow the master's rectangles and ovals rather
 * than the grid's cells.
 */
final class RegionShapes {

  /** The height of a row in stage pixels. */
  static final double STEP = 2;

  private final List<Template.Area> areas;
  private final double w, h;
  private final int rows;
  /** Per region and row the stretches, computed when first asked. */
  private final List<double[]>[][] cache;

  @SuppressWarnings("unchecked")
  RegionShapes(PaintGrid grid, Template template) {
    this.areas = template.areas();
    this.w = grid.width();
    this.h = grid.height();
    this.rows = (int) Math.floor(this.h / STEP);
    this.cache = new List[this.areas.size()][];
  }

  /** The centre of row {@code k}, in stage y; row 0 is at the top. */
  double rowY(int k) {
    return this.h / 2 - STEP / 2 - k * STEP;
  }

  /** The first row whose centre lies at or below stage y {@code y}. */
  int firstRowBelow(double y) {
    return Math.max(0, (int) Math.ceil((this.h / 2 - STEP / 2 - y) / STEP));
  }

  int rows() {
    return this.rows;
  }

  /** The colour region {@code region} asks for. */
  painter.core.Paint paint(int region) {
    return this.areas.get(region).want().paint;
  }

  /** The stretches (stage x, left and right) region {@code region} shows on row {@code k}. */
  @SuppressWarnings("unchecked")
  List<double[]> spans(int region, int k) {
    if (k < 0 || k >= this.rows) {
      return List.of();
    }
    if (this.cache[region] == null) {
      this.cache[region] = new List[this.rows];
    }
    List<double[]> s = this.cache[region][k];
    if (s == null) {
      s = this.visible(region, this.rowY(k));
      this.cache[region][k] = s;
    }
    return s;
  }

  private List<double[]> visible(int region, double y) {
    double fy = (this.h / 2 - y) / this.h;
    List<double[]> spans = new ArrayList<>();
    double[] own = this.span(this.areas.get(region), fy);
    if (own == null) {
      return spans;
    }
    spans.add(own);
    for (int k = region + 1; k < this.areas.size(); k++) {
      double[] over = this.span(this.areas.get(k), fy);
      if (over != null) {
        spans = minus(spans, List.of(over));
      }
    }
    return spans;
  }

  /** Where an area crosses a row (fy a fraction from the top), in stage x, or null. */
  private double[] span(Template.Area a, double fy) {
    if (fy < a.y0() || fy >= a.y1()) {
      return null;
    }
    double l = a.x0(), r = a.x1();
    if (a.round()) {
      double cx = (a.x0() + a.x1()) / 2, rx = (a.x1() - a.x0()) / 2, ry = (a.y1() - a.y0()) / 2;
      double dy = (fy - (a.y0() + ry)) / ry;
      double half = rx * Math.sqrt(Math.max(0, 1 - dy * dy));
      l = cx - half;
      r = cx + half;
    }
    return new double[] {-this.w / 2 + l * this.w, -this.w / 2 + r * this.w};
  }

  /** The parts of the spans {@code a} outside every span of {@code b}. */
  static List<double[]> minus(List<double[]> a, List<double[]> b) {
    List<double[]> out = new ArrayList<>(a);
    for (double[] cut : b) {
      List<double[]> next = new ArrayList<>();
      for (double[] s : out) {
        if (cut[1] <= s[0] || cut[0] >= s[1]) {
          next.add(s);
          continue;
        }
        if (cut[0] > s[0]) {
          next.add(new double[] {s[0], cut[0]});
        }
        if (cut[1] < s[1]) {
          next.add(new double[] {cut[1], s[1]});
        }
      }
      out = next;
    }
    return out;
  }
}
