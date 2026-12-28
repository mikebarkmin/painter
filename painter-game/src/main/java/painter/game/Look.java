package painter.game;

import org.openpatch.scratch.Color;
import painter.core.Paint;
import painter.core.Palette;

/** Colours and text sizes shared by every screen. */
public final class Look {

  private Look() {}

  public static final Color INK = new Color(30, 26, 46);
  /** Around the arena's floor: the dark studio the camera sees past the edges. */
  public static final Color STUDIO = new Color(52, 42, 64);
  public static final Color CANVAS = new Color(244, 236, 220);
  public static final Color WHITE = new Color(255, 255, 255);
  public static final Color MUTED = new Color(79, 69, 92);
  public static final Color GOOD = new Color(63, 163, 77);
  public static final Color BAD = new Color(230, 57, 70);
  /** Status text on cream cards. Keep the brighter colours for meters and arena effects. */
  public static final Color POSITIVE = rgb(0x146338);
  public static final Color NEGATIVE = rgb(0xa32337);
  /** The stress bar: a stormy purple. */
  public static final Color STRESS = new Color(132, 84, 168);
  /** A deep breath: mint. */
  public static final Color CALM = new Color(150, 230, 200);
  public static final Color GOLD = new Color(246, 196, 49);
  public static final Color ENEMY = rgb(Paint.ENEMY_RGB);

  /** Patrick Hand (OFL) for text, Lilita One (OFL) for headings. */
  public static final String FONT = "assets/fonts/PatrickHand-Regular.ttf";
  public static final String HEADING = "assets/fonts/LilitaOne-Regular.ttf";

  public static final double SMALL = 15;
  public static final double TEXT = 19;
  public static final double TEXT_BIG = 26;
  public static final double TEXT_HUGE = 52;

  public static Color rgb(int rgb) {
    return new Color(rgb >> 16 & 0xff, rgb >> 8 & 0xff, rgb & 0xff);
  }

  /** The palette of the run being played, or the one picked for the next run. */
  public static Palette palette() {
    return Session.run != null ? Session.run.palette() : Session.palette;
  }

  private static final Color[][] COLOURS = new Color[Palette.values().length][];

  /** A paint's colour in the run's {@link Palette}. */
  public static Color of(Paint paint) {
    return of(palette(), paint);
  }

  public static Color of(Palette palette, Paint paint) {
    Color[] colours = COLOURS[palette.ordinal()];
    if (colours == null) {
      colours = new Color[8];
      for (Paint p : Paint.values()) {
        colours[p.mask] = rgb(palette.rgb(p));
      }
      COLOURS[palette.ordinal()] = colours;
    }
    return colours[paint.mask];
  }

  /** {@code c} mixed with black by {@code amount} (0 to 1). */
  public static Color darker(Color c, double amount) {
    return new Color(c.getRed() * (1 - amount), c.getGreen() * (1 - amount), c.getBlue() * (1 - amount));
  }

  /** {@code c} mixed with white by {@code amount} (0 to 1). */
  public static Color lighter(Color c, double amount) {
    return new Color(c.getRed() + (255 - c.getRed()) * amount, c.getGreen() + (255 - c.getGreen()) * amount,
        c.getBlue() + (255 - c.getBlue()) * amount);
  }

  /** Near a goal, show hundredths. A shortfall must never look like a tie. */
  public static String goal(double share) {
    return Math.abs(share * 100 - Math.rint(share * 100)) < 1e-8 ? percent(share) : precise(share);
  }

  public static String progress(double score, double target) {
    if (score < target && Math.round(score * 10000) == Math.round(target * 10000)) {
      return "<" + goal(target);
    }
    return Math.abs(score - target) < 0.01 ? precise(score) : percent(score);
  }

  public static String precise(double share) {
    return String.format(java.util.Locale.ROOT, "%.2f%%", share * 100);
  }

  public static String percent(double share) {
    return Math.round(share * 100) + "%";
  }
}
