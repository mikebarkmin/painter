package painter.game;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.openpatch.scratch.Color;

/** Check the actual fills under labels, including the generated button artwork. */
class UiContrastTest {
  @Test
  void labelsContrastWithTheirBackgrounds() throws IOException {
    for (String face : new String[] {"button", "button_blue", "button_red", "button_grey"}) {
      check(face, Look.INK);
      check(face + "_hover", Look.INK);
    }
    for (String paper : new String[] {"panel", "card"}) {
      check(paper, Look.INK, Look.MUTED, Look.POSITIVE, Look.NEGATIVE);
    }
    check("card_dark", Look.CANVAS, Look.GOLD);
    check("panel_dark", Look.CANVAS, Look.GOLD);
  }

  private static void check(String face, Color... labels) throws IOException {
    var image = ImageIO.read(UiContrastTest.class.getResource("/" + Art.ui(face)));
    int pixel = image.getRGB(image.getWidth() / 2, image.getHeight() / 2);
    // For dark panels assume the lightest possible backdrop behind the translucent fill.
    Color background = Look.lighter(Look.rgb(pixel), 1 - (pixel >>> 24) / 255.0);
    for (Color label : labels) {
      double a = luminance(background), b = luminance(label);
      double contrast = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
      assertTrue(contrast >= 4.5, face + " with " + label + " has contrast " + contrast);
    }
  }

  private static double luminance(Color c) {
    return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
  }

  private static double linear(double channel) {
    double s = channel / 255;
    return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
  }
}
