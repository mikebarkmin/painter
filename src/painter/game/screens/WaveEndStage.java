package painter.game.screens;

import painter.core.Lang;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Window;
import painter.core.Run;
import painter.core.WaveResult;
import painter.core.WavePlan;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;
import painter.game.arena.GuideLayer;
import painter.game.ui.Button;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;
import painter.game.ui.Panel;
import painter.game.ui.StarToggle;
import painter.game.ui.TitleField;

/** After a wave: the finished painting in its frame, how it went and what it pays. */
public final class WaveEndStage extends ScreenStage {

  /** Where the lamps of the gallery wall hang (bg/gallery.png). */
  public static final double LAMP_LEFT = -316, LAMP_MIDDLE = 0, LAMP_RIGHT = 315;
  /** Where the painting hangs, and how wide: the arena's camera ends a wave showing its floor just there. */
  public static final double PAINTING_X = LAMP_MIDDLE, PAINTING_Y = 60, PAINTING_W = 330;

  public WaveEndStage(Run run, WaveSpec wave, WaveResult result, Gallery.Painting painting, boolean fell) {
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    boolean passed = result.passed() && !fell;
    if (!passed) {
      // the run is lost: it cannot be continued from the shop before this wave
      painter.game.SavedRun.clear();
    }
    boolean master = wave.isBoss();
    // three lamps hang on the wall: the painting under the middle one, the result under the right
    // one, and under the left one the original (for a master study) or the painter who made it
    double pw = PAINTING_W, ph = pw * 9 / 16, py = PAINTING_Y;
    FramedPainting framed = new FramedPainting(this, painting, PAINTING_X, py, pw, ph);
    painter.game.Sfx.play(this, "frame", 50);
    // the plaque: a click renames the painting; the star hangs it in the gallery
    double plaque = py - ph / 2 - 58;
    this.add(new TitleField(painting, LAMP_MIDDLE - 36, plaque, 336, 44, Look.TEXT, 30));
    this.add(new Panel("card_dark", 0, plaque - 42, 374, 36).withSlice(12));
    Label hint = new Label(Lang.t(painting.starred ? "end.starred" : "end.star"), LAMP_MIDDLE, plaque - 40, 16,
        Look.CANVAS);
    this.add(hint);
    this.add(new StarToggle(painting, LAMP_MIDDLE + 164, plaque + 2, 100,
        on -> hint.showText(Lang.t(on ? "end.starred" : "end.star"))));
    if (!passed) {
      // the run is over: said across the top, and on a sash across the painting, dimmed
      this.add(new Panel("button_red", 0, 228, 560, 62).withSlice(14));
      this.add(new Label(Lang.t("end.runOver"), 0, 232, Look.TEXT_BIG, Look.INK).heading());
      framed.picture().setTint(new org.openpatch.scratch.Color(150, 145, 160));
      this.add(new Panel("button_red", PAINTING_X, py, pw + 40, 50).withSlice(14));
      this.add(new Label(Lang.t(fell ? "end.sashFell" : "end.sashShort"), PAINTING_X, py + 4, Look.TEXT_BIG,
          Look.INK).heading());
    }
    if (master) {
      GuideLayer.original(this, wave.template(), LAMP_LEFT, 95, 160, 90);
      this.add(new Panel("card_dark", LAMP_LEFT, 28, 196, 38));
      this.add(new Label(Lang.t("end.original"), LAMP_LEFT, 30, Look.TEXT, Look.CANVAS));
    } else {
      org.openpatch.scratch.Sprite artist = new org.openpatch.scratch.Sprite();
      artist.addCostume("artist", Art.character(run.character().id));
      artist.setSize(150);
      artist.setLayer(Layer.UI);
      artist.disableHitbox();
      artist.setPosition(LAMP_LEFT, 70);
      this.add(artist);
      this.add(new Panel("card_dark", LAMP_LEFT, -23, 232, 62));
      this.add(new Label(Lang.t("end.paintedBy"), LAMP_LEFT, -10, Look.SMALL, Look.CANVAS));
      this.add(new Label(run.character().label(), LAMP_LEFT, -34, Look.TEXT, Look.GOLD).heading());
    }

    double ix = LAMP_RIGHT + 18;
    this.add(new Panel("panel_dark", ix, passed ? 60 : 90, 266, passed ? 280 : 206));
    // the curator's word on it
    String verdict = Lang.t("end.accepted", run.curator().label());
    if (passed) {
      this.add(new Label(verdict, ix, 170, 20, Look.GOLD).heading());
    } // a lost wave says it on the banner and the sash

    double y = 132;
    this.add(new Label(Lang.t(master ? "end.accuracy" : "end.score", Look.progress(result.score(), result.target()),
        Look.goal(result.target())), ix, y, 18, Look.CANVAS));
    if (!passed) {
      double gap = result.target() - result.score();
      y -= 26;
      this.add(new Label(fell ? Lang.t("end.fellWhy")
          : Lang.t("end.missing", gap < 0.0001 ? "<0.01%" : Look.precise(gap)), ix, y, Look.TEXT,
          Look.lighter(Look.BAD, 0.6)));
    }
    y -= 26;
    this.add(new Label(Lang.t("frame." + painting.frame), ix, y,
        Look.SMALL, Look.GOLD));
    if (passed) {
      y -= 40;
      this.add(new Label(Lang.t("end.drops", result.drops()), ix, y, Look.TEXT, Look.CANVAS));
      y -= 22;
      this.add(new Label(Lang.t("end.above", result.overshootBonus()), ix, y, Look.TEXT, Look.CANVAS));
      if (result.commissionMet()) {
        y -= 22;
        this.add(new Label(Lang.t("end.commission", result.commission()), ix, y, Look.TEXT, Look.GOLD));
      }
      y -= 30;
      this.add(new Label(Lang.t("end.total", result.reward()), ix, y, Look.TEXT_BIG, Look.GOLD).heading());
      run.finishWave(result);
      if (run.isFinished()) {
        // the last wave is passed: finish the run, or paint on in endless mode
        Session.profile.afterWin(run.character(), run.curator());
        this.add(new Button(Lang.t("end.endless"), ix, -221, 240, 50, () -> {
          run.continueEndless();
          Window.getInstance().transitionToStage(new ShopStage(run), 0.4);
        }));
        this.add(new Button(Lang.t("end.finish"), ix, -163, 240, 44, "button_grey",
            () -> Window.getInstance().transitionToStage(new RunOverStage(true), 0.4)));
        this.add(new Label(Lang.t("end.endlessTip"), ix, -111, 15, Look.CANVAS,
            org.openpatch.scratch.TextAlign.CENTER, 250));
      } else {
        this.add(new Button(Lang.t("end.shop"), ix, -221, 240, 50, () -> Window.getInstance()
            .transitionToStage(new ShopStage(run), 0.4)));
      }
    } else {
      this.add(new Label(run.isEndless() ? Lang.t("end.overEndless", wave.number())
          : Lang.t("end.over", wave.number(), WavePlan.WAVES), ix, y - 40,
          Look.TEXT, Look.CANVAS, org.openpatch.scratch.TextAlign.CENTER, 250));
      this.add(new Button(Lang.t("end.see"), ix, -221, 240, 50, run.isWon() ? "button_blue" : "button_red",
          () -> Window.getInstance().transitionToStage(new RunOverStage(run.isWon()), 0.4)));
    }
    // what this wave unlocked, on gold ribbons under the left lamp
    java.util.List<String> fresh = Session.profile.takeFresh();
    for (int i = 0; i < fresh.size(); i++) {
      double fy = -74 - i * 30;
      this.add(new painter.game.ui.Panel("card_dark", LAMP_LEFT - 14, fy, 268, 28).withSlice(12));
      this.add(new Label(fresh.get(i), LAMP_LEFT - 14, fy + 1, 15, Look.GOLD).heading());
    }
  }
}
