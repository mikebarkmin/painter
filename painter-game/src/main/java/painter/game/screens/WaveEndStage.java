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

  public WaveEndStage(Run run, WaveSpec wave, WaveResult result, Gallery.Painting painting, boolean fell) {
    this.addBackdrop("gallery", Art.bg("gallery"), true);
    boolean passed = result.passed() && !fell;
    boolean master = wave.isBoss();
    double pw = master ? 448 : 512, ph = pw * 9 / 16;
    double px = master ? -170 : -150, py = 70;
    new FramedPainting(this, painting, px, py, pw, ph);
    painter.game.Sfx.play(this, "frame", 50);
    this.add(new Panel("panel", px, py - ph / 2 - 52, Math.min(pw, 460), 46));
    this.add(new Label(painting.title, px, py - ph / 2 - 50, Look.TEXT, Look.INK));
    if (master) {
      // the original beside the copy
      new GuideLayer(this, Layer.UI).draw(wave.template(), 230, 195, 200, 112.5, 0);
      this.add(new Label("The original", 330, 66, Look.TEXT, Look.CANVAS));
    }

    double ix = 330;
    String verdict = fell ? "You fell!" : passed ? "Wave " + wave.number() + " painted!" : "Not enough paint...";
    this.add(new Label(verdict, ix, master ? 20 : 200, Look.TEXT_BIG, passed ? Look.GOLD : Look.BAD).heading());
    double y = master ? -14 : 160;
    this.add(new Label((master ? "Accuracy " : "Painted ") + Look.percent(result.score()) + " of "
        + Look.percent(result.target()), ix, y, Look.TEXT, Look.CANVAS));
    if (wave.commission() != null) {
      y -= 26;
      this.add(new Label("Client: " + wave.commission().description() + (result.commissionMet() ? " - met" : " - missed"),
          ix, y, Look.SMALL, result.commissionMet() ? Look.lighter(Look.GOOD, 0.45) : Look.lighter(Look.MUTED, 0.5)));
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
          Look.TEXT, Look.CANVAS));
      this.add(new Button("See the run", ix, -230, 220, 50, "button_red",
          () -> Window.getInstance().transitionToStage(new RunOverStage(false), 0.4)));
    }
  }
}
