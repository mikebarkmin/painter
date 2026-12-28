package painter.game.screens;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import painter.core.Lang;
import painter.core.Run;
import painter.core.Stat;
import painter.core.Stats;
import painter.game.Look;
import painter.game.Sfx;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/**
 * Over the shop: every one of the painter's numbers, green where items made it better than at the
 * start of the run, red where they made it worse.
 */
public final class StatsCard extends Stage {

  public StatsCard(Run run) {
    Sfx.load(this);
    this.add(new Panel("panel", 0, 0, 720, 490));
    this.add(new Label(Lang.t("stats.title"), 0, 211, Look.TEXT_BIG, Look.INK).heading());
    this.add(new Label(Lang.t("stats.hint"), 0, 179, 17, Look.MUTED));
    Stats now = run.stats(), base = run.baseStats();
    Stat[] stats = Stat.values();
    int perColumn = (stats.length + 1) / 2;
    for (int i = 0; i < stats.length; i++) {
      Stat st = stats[i];
      double x = i < perColumn ? -325 : 25, y = 144 - (i % perColumn) * 25;
      double diff = st.get(now) - st.get(base);
      boolean same = Math.abs(diff) < 1e-9;
      this.add(new Label(st.label(), x, y, Look.TEXT, Look.INK, TextAlign.LEFT, 0));
      this.add(new Label(st.show(now), x + 300, y, Look.TEXT,
          same ? Look.INK : st.isGood(diff) ? Look.POSITIVE : Look.NEGATIVE, TextAlign.RIGHT, 0).heading());
    }
    this.add(new Button(Lang.t("stats.close"), 0, -201, 180, 42, "button_grey", this::close));
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE || key == KeyCode.ENTER || key == KeyCode.SPACE) {
      this.close();
    }
  }
}
