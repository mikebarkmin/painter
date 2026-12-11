package painter.game;

import org.openpatch.scratch.Color;
import painter.core.Paint;

/** Colours and text sizes shared by every screen. */
public final class Look {

  private Look() {}

  public static final Color INK = new Color(30, 26, 46);
  public static final Color CANVAS = new Color(244, 236, 220);
  public static final Color WHITE = new Color(255, 255, 255);
  public static final Color MUTED = new Color(150, 142, 160);
  public static final Color GOOD = new Color(63, 163, 77);
  public static final Color BAD = new Color(230, 57, 70);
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

  public static Color of(Paint paint) {
    return rgb(paint.rgb);
  }

  /** {@code c} mixed with white by {@code amount} (0 to 1). */
  public static Color lighter(Color c, double amount) {
    return new Color(c.getRed() + (255 - c.getRed()) * amount, c.getGreen() + (255 - c.getGreen()) * amount,
        c.getBlue() + (255 - c.getBlue()) * amount);
  }

  public static String percent(double share) {
    return Math.round(share * 100) + "%";
  }
}
