package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Pen;
import painter.core.PaintGrid;
import painter.core.Technique;
import painter.game.Look;

/**
 * How one cell of paint looks, by the technique that put it down, so a floor shows its brushwork:
 * sprayed paint is speckled, splashes are round blobs that sometimes drip, brushwork is a streaked
 * stroke along the swing, spread paint is a broad band with a lighter stripe, dabs are dots with a
 * dark rim and a glint. Each cell varies a little by a hash of its place, the same every time it
 * is drawn again.
 */
final class Marks {

  private Marks() {}

  /** Draws cell (col, row) in {@code colour}; {@code angle} in degrees, 0 to the right. */
  static void draw(Pen pen, PaintGrid grid, int col, int row, Color colour, boolean wet, Technique technique,
      double angle) {
    int h = col * 73856093 ^ row * 19349663;
    double shade = 0.96 + ((h >>> 7) & 15) / 15.0 * 0.06;
    Color c = new Color(Math.min(255, colour.getRed() * shade), Math.min(255, colour.getGreen() * shade),
        Math.min(255, colour.getBlue() * shade));
    if (wet) {
      c = Look.lighter(c, 0.25);
    }
    double cs = grid.cellSize();
    double x = grid.centerX(col) + (((h >>> 3) & 3) - 1.5) * 0.4, y = grid.centerY(row) + (((h >>> 12) & 3) - 1.5) * 0.4;
    double a = Math.toRadians(angle), ux = Math.cos(a), uy = Math.sin(a), px = -uy, py = ux;
    if (technique == null) {
      dot(pen, x, y, cs * 2.1, c);
      return;
    }
    switch (technique) {
      case SPLASHING -> {
        dot(pen, x, y, cs * 2.1, c);
        if (((h >>> 17) & 7) == 0) {
          // a drip runs down from the splash
          line(pen, x, y - cs * 0.4, x, y - cs * 1.4, cs * 0.75, c);
        }
      }
      case SPREADING -> {
        line(pen, x - ux * cs * 0.8, y - uy * cs * 0.8, x + ux * cs * 0.8, y + uy * cs * 0.8, cs * 2.0, c);
        double o = (((h >>> 9) & 3) - 1.5) * cs * 0.35;
        line(pen, x + px * o - ux * cs, y + py * o - uy * cs, x + px * o + ux * cs, y + py * o + uy * cs,
            cs * 0.35, Look.lighter(c, 0.18));
      }
      case BRUSHWORK -> {
        line(pen, x - ux * cs * 1.1, y - uy * cs * 1.1, x + ux * cs * 1.1, y + uy * cs * 1.1, cs * 1.5, c);
        Color bristle = Look.darker(c, 0.14);
        for (double o : new double[] {-0.38, 0.38}) {
          double ox = px * o * cs, oy = py * o * cs, len = cs * (1.0 + ((h >>> 21) & 3) * 0.12);
          line(pen, x + ox - ux * len, y + oy - uy * len, x + ox + ux * len, y + oy + uy * len, cs * 0.22, bristle);
        }
      }
      case SPRAYING -> {
        dot(pen, x, y, cs * 1.8, Look.lighter(c, 0.12));
        Color speck = Look.darker(c, 0.12);
        for (int k = 0; k < 3; k++) {
          int bits = h >>> (k * 6 + 2);
          double sx = ((bits & 7) / 7.0 - 0.5) * cs * 1.6, sy = (((bits >>> 3) & 7) / 7.0 - 0.5) * cs * 1.6;
          dot(pen, x + sx, y + sy, cs * 0.42, speck);
        }
      }
      case DABBING -> {
        dot(pen, x, y, cs * 1.9, Look.darker(c, 0.28));
        dot(pen, x, y, cs * 1.45, c);
        dot(pen, x - cs * 0.25, y + cs * 0.25, cs * 0.4, Look.lighter(c, 0.35));
      }
    }
  }

  static void dot(Pen pen, double x, double y, double size, Color c) {
    line(pen, x, y, x, y, size, c);
  }

  static void line(Pen pen, double x0, double y0, double x1, double y1, double size, Color c) {
    pen.setColor(c);
    pen.setSize(size);
    pen.setPosition(x0, y0);
    pen.down();
    pen.setPosition(x1, y1);
    pen.up();
  }
}
