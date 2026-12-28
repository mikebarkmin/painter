package painter.game.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import painter.core.ItemType;
import painter.core.Lang;
import painter.core.Offer;
import painter.core.Run;
import painter.core.Stats;
import painter.core.Tool;
import painter.game.Look;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/**
 * A tool's card in the shop while the pointer rests on it: its numbers with the items carried, and
 * what each item on offer would do for it (damage, paint and range), so the right one is found.
 */
final class ToolTip {

  private final Stage stage;
  private final List<Runnable> parts = new ArrayList<>(); // each takes a piece away

  ToolTip(Stage stage) {
    this.stage = stage;
  }

  /**
   * Shows the card for {@code tool} in the right half of the shop's lower panel: its numbers on the
   * left, the items on offer on the right.
   */
  void show(Run run, Tool tool) {
    this.hide();
    Stats s = run.stats();
    double left = -28, right = 186, top = -93;
    this.put(new Label(tool.label(), left, top, tool.label().length() > 19 ? 15 : 17, Look.GOLD, TextAlign.LEFT, 0).heading());
    String[] numbers = {tool.type().technique.label(), Lang.t("tip.damage", one(tool.damage(s))),
        Lang.t("tip.rate", one(tool.rate(s))), Lang.t("tip.splash", whole(tool.splash(s))),
        Lang.t("tip.range", whole(tool.range(s))),
        tool.dryTime(s) < 0.1 ? Lang.t("tip.dryNow") : Lang.t("tip.dry", one(tool.dryTime(s)))};
    for (int i = 0; i < numbers.length; i++) {
      this.put(new Label(numbers[i], left, top - 19 - i * 15, 14, i == 0 ? MUTED : Look.CANVAS, TextAlign.LEFT, 0));
    }
    this.put(new Label(Lang.t("tip.offers"), right, top, 14, MUTED, TextAlign.LEFT, 0));
    int row = 0;
    for (Offer offer : run.shop().offers()) {
      if (!(offer instanceof Offer.ItemOffer o)) {
        continue;
      }
      ItemType item = o.item();
      Tool.Change c = tool.change(s, run.statsWith(item));
      if (!c.matters()) {
        continue;
      }
      List<String> parts = new ArrayList<>();
      add(parts, "tip.gain.damage", c.damage());
      add(parts, "tip.gain.paint", c.paint());
      add(parts, "tip.gain.range", c.range());
      boolean up = c.damage() > -0.005 && c.paint() > -0.005 && c.range() > -0.005;
      boolean down = c.damage() < 0.005 && c.paint() < 0.005 && c.range() < 0.005;
      Color colour = up ? GOOD : down ? BAD : Look.CANVAS;
      this.put(new Label(item.label(), right, top - 20 - row * 26, 14, colour, TextAlign.LEFT, 0).heading());
      this.put(new Label(String.join(", ", parts), right + 8, top - 35 - row * 26, 14, colour, TextAlign.LEFT, 0));
      row++;
    }
    if (row == 0) {
      this.put(new Label(Lang.t("tip.noOffer"), right, top - 20, 14, Look.CANVAS, TextAlign.LEFT, 0));
    }
  }

  /** Colours that read on the dark panel. */
  private static final Color MUTED = Look.lighter(Look.MUTED, 0.5), GOOD = Look.CALM,
      BAD = Look.lighter(Look.BAD, 0.55);

  void hide() {
    this.parts.forEach(Runnable::run);
    this.parts.clear();
  }

  private void put(Sprite s) {
    this.stage.add(s);
    s.goToFrontLayer();
    this.parts.add(s::remove);
  }

  private void put(org.openpatch.scratch.Text t) {
    this.stage.add(t);
    t.goToFrontLayer();
    this.parts.add(t::remove);
  }

  private static void add(List<String> parts, String key, double share) {
    if (Math.abs(share) >= 0.005) {
      parts.add(Lang.t(key, String.format(Locale.ROOT, "%+.0f%%", share * 100)));
    }
  }

  private static String one(double v) {
    return String.format(Locale.ROOT, "%.1f", v);
  }

  private static String whole(double v) {
    return String.valueOf(Math.round(v));
  }
}
