package painter.game.screens;

import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import painter.core.Lang;
import painter.core.SeedCode;
import painter.game.Clipboard;
import painter.game.Look;
import painter.game.ui.Button;
import painter.game.ui.Label;

/** A run's seed as its code, with a button that copies it, to play the run again or share it. */
final class SeedLine {

  private SeedLine() {}

  /** Adds "Seed XXXX-XXXX-XXXXX [Copy]" centred on (x, y). */
  static void add(Stage stage, long seed, double x, double y) {
    add(stage, seed, x, y, Look.MUTED);
  }

  /** As {@link #add(Stage, long, double, double)}, the text in {@code colour}. */
  static void add(Stage stage, long seed, double x, double y, org.openpatch.scratch.Color colour) {
    String code = SeedCode.format(seed);
    Label label = new Label(Lang.t("seed.shown", code), x - 54, y, 17, colour, TextAlign.CENTER, 0);
    stage.add(label);
    stage.add(new Button(Lang.t("seed.copy"), x + 104, y - 2, 98, 36, "button_grey", () -> {
      boolean ok = Clipboard.copy(code);
      label.showText(Lang.t(ok ? "seed.copied" : "seed.shown", code));
    }));
  }
}
