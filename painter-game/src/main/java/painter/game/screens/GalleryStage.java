package painter.game.screens;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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

/** Every painting ever finished, six to a wall; click one to see it large with its plaque. */
public final class GalleryStage extends ScreenStage {

  private static final int PER_PAGE = 6;
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH);

  private final List<Gallery.Painting> paintings = Session.gallery.paintings();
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
      this.add(new Label("No paintings yet. Every wave you finish hangs here.", 0, 40, Look.TEXT_BIG, Look.CANVAS));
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
      double x = lamps[i % 3], y = 92 - (i / 3) * 196;
      Gallery.Painting p = this.paintings.get(index);
      this.shown.add(new FramedPainting(this, p, x, y, w, h));
      this.add(new Label(shorten(p.title, 34), x, y - h / 2 - 30, Look.SMALL, Look.CANVAS));
    }
    this.add(new Label("Gallery", 0, -232, 34, Look.CANVAS).heading());
    if (pages > 1) {
      this.add(new Label((this.page + 1) + " / " + pages, 250, -238, Look.TEXT, Look.CANVAS));
      Button prev = new Button("<", 190, -240, 50, 40, "button_grey", () -> {
        this.page = (this.page + pages - 1) % pages;
        this.rebuild();
      });
      Button next = new Button(">", 310, -240, 50, 40, "button_grey", () -> {
        this.page = (this.page + 1) % pages;
        this.rebuild();
      });
      this.add(prev);
      this.add(next);
    }
    this.add(new Button("Back", -380, -240, 140, 44, "button_grey",
        () -> Window.getInstance().transitionToStage(new TitleStage(), 0.4)));
  }

  private void buildOpen() {
    Gallery.Painting p = this.open;
    // hangs under the middle lamp, its plaque below
    double w = 440, h = w * 9 / 16;
    new FramedPainting(this, p, 0, 28, w, h);
    this.add(new Panel("panel", 0, -170, 520, 70));
    this.add(new Label(p.title, 0, -156, Look.TEXT, Look.INK));
    String date = DATE.format(Instant.ofEpochMilli(p.time).atZone(ZoneId.systemDefault()));
    this.add(new Label("Run " + p.run + ", wave " + p.wave + " - " + (p.master.isEmpty() ? "painted " : "accuracy ")
        + Look.percent(p.score) + " - " + date, 0, -182, Look.SMALL, Look.lighter(Look.INK, 0.35)));
    this.add(new Button("Back", -380, -240, 140, 44, "button_grey", () -> {
      this.open = null;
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

  private static String shorten(String s, int n) {
    return s.length() <= n ? s : s.substring(0, n - 1) + "...";
  }
}
