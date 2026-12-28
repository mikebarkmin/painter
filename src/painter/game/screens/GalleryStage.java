package painter.game.screens;

import painter.core.Lang;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Window;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;
import painter.game.ui.Panel;
import painter.game.ui.TitleField;

/**
 * The starred paintings, six to a wall; click one to see it large with its plaque, rename it or
 * take it down.
 */
public final class GalleryStage extends ScreenStage {

  private static final int PER_PAGE = 6;

  private List<Gallery.Painting> paintings = Session.gallery.paintings();
  private final List<FramedPainting> shown = new ArrayList<>();
  private int page;
  private Gallery.Painting open;

  public GalleryStage() {
    this.build();
  }

  @Override
  protected void build() {
    this.shown.clear();
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    if (this.open != null) {
      this.buildOpen();
      return;
    }

    if (this.paintings.isEmpty()) {
      this.add(new Panel("panel_dark", 0, 22, 700, 106));
      this.add(new Label(Lang.t("gallery.empty"), 0, 25, 24, Look.CANVAS,
          org.openpatch.scratch.TextAlign.CENTER, 640));
    }
    int pages = Math.max(1, (this.paintings.size() + PER_PAGE - 1) / PER_PAGE);
    double w = 224, h = w * 9 / 16;
    for (int i = 0; i < PER_PAGE; i++) {
      int index = this.page * PER_PAGE + i;
      if (index >= this.paintings.size()) {
        break;
      }
      // one column under each lamp of the wall
      double[] lamps = {WaveEndStage.LAMP_LEFT, WaveEndStage.LAMP_MIDDLE, WaveEndStage.LAMP_RIGHT};
      double x = lamps[i % 3], y = 112 - (i / 3) * 199;
      Gallery.Painting p = this.paintings.get(index);
      this.shown.add(new FramedPainting(this, p, x, y, w, h));
      double caption = y - h / 2 - 33;
      this.add(new Panel("card_dark", x, caption, 266, 32).withSlice(12));
      this.add(new Label(shorten(p.title, 29), x, caption + 2, 16, Look.CANVAS));
    }
    this.add(new Label(Lang.t("button.gallery"), 0, -228, 32, Look.CANVAS).heading());
    if (pages > 1) {
      this.add(new Label((this.page + 1) + " / " + pages, 250, -228, Look.TEXT, Look.CANVAS));
      Button prev = new Button("<", 190, -230, 50, 40, "button_grey", () -> {
        this.page = (this.page + pages - 1) % pages;
        this.rebuild();
      });
      Button next = new Button(">", 310, -230, 50, 40, "button_grey", () -> {
        this.page = (this.page + 1) % pages;
        this.rebuild();
      });
      this.add(prev);
      this.add(next);
    }
    this.add(new Button(Lang.t("button.back"), -380, -230, 140, 44, "button_grey",
        () -> Window.getInstance().transitionToStage(new TitleStage(), 0.4)));
  }

  private void buildOpen() {
    Gallery.Painting p = this.open;
    // hangs under the middle lamp, its plaque below
    double w = 440, h = w * 9 / 16;
    new FramedPainting(this, p, 0, 47, w, h);
    this.add(new Panel("panel", 0, -159, 540, 92));
    this.add(new TitleField(p, 0, -141, 440, 38, Look.TEXT, 34));
    // dates read the way the language writes them: "11 Dec 2026", "11. Dez. 2026"
    String date = formatDate(p.time);
    this.add(new Label(Lang.t(p.master.isEmpty() ? "gallery.plaque" : "gallery.plaque.master", p.run, p.wave,
        Look.percent(p.score), date), 0, -179, 17, Look.MUTED));
    this.add(new Button(Lang.t("button.back"), -380, -230, 140, 44, "button_grey", () -> {
      this.open = null;
      this.rebuild();
    }));
    // takes it off the wall: it is gone from the gallery (its run's last screen still had it)
    this.add(new Button(Lang.t("gallery.remove"), 330, -230, 250, 44, "button_red", () -> {
      Session.gallery.star(p, false);
      this.open = null;
      this.paintings = Session.gallery.paintings();
      int pages = Math.max(1, (this.paintings.size() + PER_PAGE - 1) / PER_PAGE);
      this.page = Math.min(this.page, pages - 1);
      this.rebuild();
    }));
  }

  @Override
  public void whenMouseClicked(org.openpatch.scratch.MouseCode button) {
    if (this.open != null) {
      return;
    }
    for (int i = 0; i < this.shown.size(); i++) {
      if (this.shown.get(i).isHovered()) {
        this.open = this.paintings.get(this.page * PER_PAGE + i);
        this.rebuild();
        return;
      }
    }
  }

  /**
   * The painting's date as the language writes it: "11 Dec 2026" or "11. Dez. 2026".
   * Codebude's runtime has no {@code java.time.format.DateTimeFormatter} and no
   * {@code Instant.ofEpochMilli}, so the civil date is computed from the epoch days (Howard
   * Hinnant's algorithm) and the month names are here.
   */
  private static String formatDate(long millis) {
    // days since the civil epoch (1970-01-01), shifted to the March-based civil calendar;
    // all values are positive for any date after 1970, so / and % match floorDiv/floorMod
    long z = millis / 86_400_000L + 719_468;
    long era = z / 146_097;
    long doe = z - era * 146_097;
    long yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365;
    long y = yoe + era * 400;
    long doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    long mp = (5 * doy + 2) / 153;
    long d = doy - (153 * mp + 2) / 5 + 1;
    long m = mp + (mp < 10 ? 3 : -9);
    y += m <= 2 ? 1 : 0;
    String[] months = Lang.language().equals("de")
        ? new String[] {"Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez."}
        : new String[] {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    return Lang.language().equals("de")
        ? d + ". " + months[(int) m - 1] + " " + y
        : d + " " + months[(int) m - 1] + " " + y;
  }

  private static String shorten(String s, int n) {
    return s.length() <= n ? s : s.substring(0, n - 1) + "...";
  }
}
