package painter.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A masterpiece to copy on a boss wave, as a paint-by-numbers layout: rectangles in fractions of
 * the arena (0 to 1, origin top left), each asking for a primary colour, for bare floor, or being a
 * line that does not count. Later rectangles lie on top of earlier ones.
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

  public record Area(double x0, double y0, double x1, double y1, Want want) {}

  private final String name;
  private final List<Area> areas;

  public Template(String name, List<Area> areas) {
    this.name = name;
    this.areas = List.copyOf(areas);
  }

  public String name() {
    return this.name;
  }

  public List<Area> areas() {
    return this.areas;
  }

  /** What the layout wants at a point of the arena (fractions), BARE where nothing is laid. */
  public Want wantAt(double fx, double fy) {
    Want want = Want.BARE;
    for (Area a : this.areas) {
      if (fx >= a.x0 && fx < a.x1 && fy >= a.y0 && fy < a.y1) {
        want = a.want;
      }
    }
    return want;
  }

  /**
   * How much of the copy is right: the share of counted cells (all but lines) that hold what the
   * layout wants. A colour is right when the cell's paint contains it; bare floor is right when
   * the cell holds no paint of the player's.
   */
  public double accuracy(PaintGrid grid) {
    int right = 0, counted = 0;
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < grid.cols(); col++) {
        Want want = this.wantAt((col + 0.5) / grid.cols(), (row + 0.5) / grid.rows());
        if (want == Want.LINE) {
          continue;
        }
        counted++;
        Paint p = grid.paintAt(col, row);
        if (want == Want.BARE ? p == null : p != null && p.contains(want.paint)) {
          right++;
        }
      }
    }
    return counted == 0 ? 0 : (double) right / counted;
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
    return new Template("Composition in Primaries", a);
  }
}
