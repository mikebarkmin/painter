package painter.game.screens;

import java.util.List;
import org.openpatch.scratch.Window;
import painter.core.Lang;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;
import painter.game.ui.Panel;
import painter.game.ui.StarToggle;
import painter.game.ui.TitleField;

/**
 * The end of a run: every painting it left behind, ten to a wall. A star keeps one in the gallery;
 * a click on a title renames it.
 */
public final class RunOverStage extends ScreenStage {

  private static final int PER_PAGE = 10;

  private final boolean won;
  private final int runNumber = Session.runNumber;
  private final List<Gallery.Painting> paintings = Session.gallery.paintingsOfRun(Session.runNumber);
  private int page;
  /** The jury that accepted a won run: kept, because the run itself is let go at once. */
  private final painter.core.Curator curator = Session.run == null ? null : Session.run.curator();
  /** In endless mode, the wave the run reached, and the furthest any endless run reached; else 0. */
  private final int endlessWave, deepest;
  /** The run's seed, to play it again or share it; null when there was no run. */
  private final Long seed = Session.run == null ? null : Session.run.seed();

  public RunOverStage(boolean won) {
    this.won = won;
    this.endlessWave = Session.run != null && Session.run.isEndless() ? Session.run.wave() : 0;
    this.deepest = this.endlessWave > 0 ? Session.profile.afterEndless(this.endlessWave) : 0;
    Session.run = null;
    painter.game.SavedRun.clear();
    this.build();
  }

  @Override
  protected void build() {
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    this.add(new Panel("panel_dark", 0, 204, 820, 114));
    this.add(new Label(this.won ? Lang.t("over.accepted", this.curator.label()) : Lang.t("over.lost", this.runNumber), 0, 230,
        36, this.won ? Look.GOLD : Look.CANVAS).heading());
    int n = this.paintings.size();
    String count = n == 1 ? Lang.t("over.one") : Lang.t("over.many", n);
    if (this.endlessWave > 0) {
      count = Lang.t("over.endless", this.endlessWave, this.deepest) + "  ·  " + count;
    }
    this.add(new Label(count, 0, 196, Look.TEXT, Look.CANVAS));
    if (n > 0) {
      this.add(new Label(Lang.t("over.hint"), 0, 171, 16, Look.lighter(Look.CANVAS, 0.2)));
    }
    int perRow = 5;
    int first = this.page * PER_PAGE;
    int visible = Math.min(PER_PAGE, n - first);
    // Give a short run or a partial last page more of the wall.
    double w = switch (visible) {
      case 1 -> 330;
      case 2 -> 300;
      case 3 -> 248;
      case 4 -> 190;
      default -> 150;
    };
    double h = w * 9 / 16;
    double border = w * 0.07;
    for (int i = first; i < n && i < first + PER_PAGE; i++) {
      int k = i - first, row = k / perRow, col = k % perRow;
      int inRow = Math.min(perRow, n - first - row * perRow);
      double x = (col - (inRow - 1) / 2.0) * (w + 2 * border + 15);
      double y = visible <= perRow ? 12 : 79 - row * 149;
      Gallery.Painting p = this.paintings.get(i);
      new FramedPainting(this, p, x, y, w, h);
      this.add(new StarToggle(p, x + w / 2 + border / 2, y + h / 2 + border / 2, 80, null));
      boolean large = w > 180;
      this.add(new TitleField(p, x, y - h / 2 - border - (large ? 24 : 18), w + 20,
          large ? 38 : 30, large ? 17 : Look.SMALL, Math.min(34, (int) (w / 8.5))));
    }
    int pages = Math.max(1, (n + PER_PAGE - 1) / PER_PAGE);
    if (this.seed != null) {
      SeedLine.add(this, this.seed, pages > 1 ? -124 : 0, -181, Look.lighter(Look.CANVAS, 0.2));
    }
    if (pages > 1) {
      this.add(new Label((this.page + 1) + " / " + pages, 154, -181, Look.TEXT, Look.CANVAS));
      this.add(new Button("<", 89, -183, 50, 36, "button_grey", () -> {
        this.page = (this.page + pages - 1) % pages;
        this.rebuild();
      }));
      this.add(new Button(">", 219, -183, 50, 36, "button_grey", () -> {
        this.page = (this.page + 1) % pages;
        this.rebuild();
      }));
    }
    this.add(new Button(Lang.t("button.newRun"), -120, -231, 200, 44, () -> Window.getInstance().transitionToStage(
        new CharacterStage(), 0.4)));
    this.add(new Button(Lang.t("button.gallery"), 120, -231, 200, 44, "button_blue", () -> Window.getInstance()
        .transitionToStage(new GalleryStage(), 0.4)));
  }
}
