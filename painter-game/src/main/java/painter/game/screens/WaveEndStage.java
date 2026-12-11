package painter.game.screens;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Window;
import painter.core.Run;
import painter.core.WaveResult;
import painter.core.WavePlan;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.arena.GuideLayer;
import painter.game.ui.Button;
import painter.game.ui.FramedPainting;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** After a wave: the finished painting in its frame, how it went and what it pays. */
public final class WaveEndStage extends ScreenStage {

  /** Where the lamps of the gallery wall hang (bg/gallery.png). */
  public static final double LAMP_LEFT = -316, LAMP_MIDDLE = 0, LAMP_RIGHT = 315;

  public WaveEndStage(Run run, WaveSpec wave, WaveResult result, Gallery.Painting painting, boolean fell) {
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    boolean passed = result.passed() && !fell;
    boolean master = wave.isBoss();
    // three lamps hang on the wall: the painting under the middle one, the result under the right
    // one, and under the left one the original (for a master study) or the painter who made it
    double pw = 330, ph = pw * 9 / 16, py = 60;
    new FramedPainting(this, painting, LAMP_MIDDLE, py, pw, ph);
    painter.game.Sfx.play(this, "frame", 50);
    this.add(new Panel("panel", LAMP_MIDDLE, py - ph / 2 - 58, 390, 44));
    this.add(new Label(painting.title, LAMP_MIDDLE, py - ph / 2 - 56, Look.TEXT, Look.INK));
    if (master) {
      new GuideLayer(this, Layer.UI).draw(wave.template(), LAMP_LEFT - 80, 140, 160, 90, 0);
      this.add(new Label("The original", LAMP_LEFT, 30, Look.TEXT, Look.CANVAS));
    } else {
      org.openpatch.scratch.Sprite artist = new org.openpatch.scratch.Sprite();
      artist.addCostume("artist", Art.character(run.character().id));
      artist.setSize(150);
      artist.setLayer(Layer.UI);
      artist.disableHitbox();
      artist.setPosition(LAMP_LEFT, 70);
      this.add(artist);
      this.add(new Label("Painted by", LAMP_LEFT, -10, Look.SMALL, Look.CANVAS));
      this.add(new Label(run.character().label, LAMP_LEFT, -34, Look.TEXT, Look.GOLD).heading());
    }

    double ix = LAMP_RIGHT;
    String verdict = fell ? "You fell!" : passed ? "Wave " + wave.number() + " painted!" : "Not enough paint...";
    this.add(new Label(verdict, ix + 10, 170, 24, passed ? Look.GOLD : Look.BAD).heading());
    double y = 132;
    this.add(new Label((master ? "Accuracy " : "Painted ") + Look.percent(result.score()) + " of "
        + Look.percent(result.target()), ix, y, Look.TEXT, Look.CANVAS));
    if (wave.commission() != null) {
      y -= 34;
      this.add(new Label("Client: " + wave.commission().description() + (result.commissionMet() ? " - met" : " - missed"),
          ix, y, Look.SMALL, result.commissionMet() ? Look.lighter(Look.GOOD, 0.45) : Look.lighter(Look.MUTED, 0.5),
          org.openpatch.scratch.TextAlign.CENTER, 250));
      y -= 10;
    }
    y -= 26;
    this.add(new Label(painting.frame.substring(0, 1).toUpperCase() + painting.frame.substring(1) + " frame", ix, y,
        Look.SMALL, Look.GOLD));
    if (passed) {
      y -= 40;
      this.add(new Label("Paint drops  " + result.drops(), ix, y, Look.TEXT, Look.CANVAS));
      y -= 22;
      this.add(new Label("Above target  " + result.overshootBonus(), ix, y, Look.TEXT, Look.CANVAS));
      if (result.commissionMet()) {
        y -= 22;
        this.add(new Label("Commission  " + result.commissionReward(), ix, y, Look.TEXT, Look.CANVAS));
      }
      y -= 30;
      this.add(new Label("Total  +" + result.reward(), ix, y, Look.TEXT_BIG, Look.GOLD));
      run.finishWave(result);
      boolean won = run.isWon();
      this.add(new Button(won ? "Finish the run" : "To the shop", ix, -230, 220, 50, () -> Window.getInstance()
          .transitionToStage(won ? new RunOverStage(true) : new ShopStage(run), 0.4)));
    } else {
      this.add(new Label("The run ends at wave " + wave.number() + " of " + WavePlan.WAVES + ".", ix, y - 40,
          Look.TEXT, Look.CANVAS, org.openpatch.scratch.TextAlign.CENTER, 250));
      this.add(new Button("See the run", ix, -230, 220, 50, "button_red",
          () -> Window.getInstance().transitionToStage(new RunOverStage(false), 0.4)));
    }
  }
}
