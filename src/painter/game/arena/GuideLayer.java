package painter.game.arena;

import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pen;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Sprite;
import painter.game.Art;
import painter.core.Paint;
import painter.core.Template;
import painter.game.Look;

/**
 * Draws a masterpiece's layout with a pen, faintly as a guide on the floor.
 * The layout is laid out once into rows of runs, each the stretch of a row where one area shows on
 * top, so every pixel is drawn once and picking another colour redraws only that colour's runs,
 * a band of rows per frame (see {@link #update()}), so the switch never stalls a frame.
 */
public final class GuideLayer {

  /** Rows of the layout are this many stage pixels apart; the pen is a pixel wider. */
  private static final double STEP = 2, SIZE = 3;
  /** Rows redrawn per frame after a colour is picked: the whole floor in about eight frames. */
  private static final int ROWS_PER_FRAME = 40;

  private final Pen pen = new Pen();
  private Template template;
  private double x, y, w, h, faint;
  private Paint selected;
  /** Per row its runs, each {from, to, area} in pixels from the left edge. */
  private List<int[][]> rows = List.of();
  /** Colours whose runs still need redrawing from row {@link #next} on. */
  private final java.util.Set<Paint> pending = java.util.EnumSet.noneOf(Paint.class);
  private int next;

  public GuideLayer(Stage stage, Layer layer) {
    this.pen.setLayer(layer);
    this.pen.setSize(SIZE);
    stage.add(this.pen);
  }

  /** Extra pigment keeps yellow distinct from the warm, bare canvas. */
  static Color tint(Paint paint, double faint) {
    return Look.lighter(Look.of(paint), paint == Paint.YELLOW ? faint * 0.75 : faint);
  }

  /** Draw the original at screen resolution, in template order, without round-ended pen rows. */
  public static void original(Stage stage, Template template, double cx, double cy, double w, double h) {
    for (Template.Area area : template.areas()) {
      // Outlines extend beyond the canvas. Clip straight edges without changing the oval radii.
      double left = area.round() ? area.x0() : Math.max(0, area.x0());
      double top = area.round() ? area.y0() : Math.max(0, area.y0());
      double right = area.round() ? area.x1() : Math.min(1, area.x1());
      double bottom = area.round() ? area.y1() : Math.min(1, area.y1());
      Sprite shape = new Sprite();
      shape.addCostume("shape", Art.ui(area.round() ? "oval" : "white"));
      shape.setLayer(Layer.UI);
      shape.disableHitbox();
      shape.setWidth((right - left) * w);
      shape.setHeight((bottom - top) * h);
      shape.setPosition(cx + (left + right - 1) * w / 2, cy - (top + bottom - 1) * h / 2);
      shape.setTint(switch (area.want()) {
        case BARE -> Look.CANVAS;
        case LINE -> Look.INK;
        default -> Look.of(area.want().paint);
      });
      stage.add(shape);
    }
  }

  void draw(Template template, double x, double y, double w, double h, double faint, Paint selected) {
    if (template != this.template || x != this.x || y != this.y || w != this.w || h != this.h) {
      this.template = template;
      this.x = x;
      this.y = y;
      this.w = w;
      this.h = h;
      this.rows = layout(template, w, h);
    }
    this.faint = faint;
    this.selected = selected;
    this.pending.clear();
    this.runs(null, 0, this.rows.size());
  }

  /** Shows {@code colour}'s areas stronger than the rest, redrawing only what changes. */
  void select(Paint colour) {
    if (colour == this.selected || this.template == null) {
      return;
    }
    if (this.selected != null) {
      this.pending.add(this.selected);
    }
    if (colour != null) {
      this.pending.add(colour);
    }
    this.selected = colour;
    this.next = 0;
  }

  /** Redraws the next band of rows of a colour switch; call once a frame. */
  void update() {
    if (this.pending.isEmpty()) {
      return;
    }
    int end = Math.min(this.rows.size(), this.next + ROWS_PER_FRAME);
    this.runs(this.pending, this.next, end);
    this.next = end;
    if (end == this.rows.size()) {
      this.pending.clear();
    }
  }

  /** Draws rows {@code from} to {@code to} of the areas wanting one of {@code only}, or all with null. */
  private void runs(java.util.Set<Paint> only, int from, int to) {
    List<Template.Area> areas = this.template.areas();
    Color[] colours = new Color[areas.size()];
    boolean[] draw = new boolean[areas.size()];
    for (int i = 0; i < colours.length; i++) {
      Template.Area area = areas.get(i);
      Paint p = area.want().paint;
      draw[i] = only == null || p != null && only.contains(p);
      colours[i] = switch (area.want()) {
        case LINE -> this.faint > 0 ? Look.lighter(Look.INK, 0.55) : Look.INK;
        case BARE -> Look.CANVAS;
        default -> tint(p, p == this.selected ? 0.48 : this.faint);
      };
    }
    int last = -1;
    for (int r = from; r < to; r++) {
      double py = this.y - SIZE / 2 - r * STEP;
      for (int[] run : this.rows.get(r)) {
        if (!draw[run[2]]) {
          continue;
        }
        if (run[2] != last) {
          this.pen.setColor(colours[run[2]]);
          last = run[2];
        }
        double left = this.x + run[0] + SIZE / 2, right = this.x + run[1] - SIZE / 2;
        this.pen.setPosition(Math.min(left, right), py);
        this.pen.down();
        this.pen.setPosition(Math.max(left, right), py);
        this.pen.up();
      }
    }
  }

  /** For each row, the stretches where one area lies on top of all others (later areas lie on top). */
  static List<int[][]> layout(Template template, double w, double h) {
    int width = (int) Math.ceil(w);
    int[] owner = new int[width];
    List<Template.Area> areas = template.areas();
    List<int[][]> rows = new ArrayList<>();
    for (double top = 0; top + SIZE / 2 <= h; top += STEP) {
      double fy = (top + SIZE / 2) / h;
      java.util.Arrays.fill(owner, -1);
      for (int i = 0; i < areas.size(); i++) {
        Template.Area a = areas.get(i);
        if (fy < a.y0() || fy >= a.y1()) {
          continue;
        }
        double x0 = a.x0(), x1 = a.x1();
        if (a.round()) {
          double rx = (x1 - x0) / 2, ry = (a.y1() - a.y0()) / 2, k = (fy - a.y0() - ry) / ry;
          double half = rx * Math.sqrt(Math.max(0, 1 - k * k));
          x0 = x0 + rx - half;
          x1 = x0 + 2 * half;
        }
        int from = Math.max(0, (int) Math.round(x0 * w)), to = Math.min(width, (int) Math.round(x1 * w));
        for (int px = from; px < to; px++) {
          owner[px] = i;
        }
      }
      List<int[]> runs = new ArrayList<>();
      for (int start = 0; start < width;) {
        int end = start + 1;
        while (end < width && owner[end] == owner[start]) {
          end++;
        }
        if (owner[start] >= 0) {
          runs.add(new int[] {start, end, owner[start]});
        }
        start = end;
      }
      rows.add(runs.toArray(int[][]::new));
    }
    return rows;
  }

  public void erase() {
    this.pen.eraseAll();
  }
}
