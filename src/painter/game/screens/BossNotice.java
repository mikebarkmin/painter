package painter.game.screens;

import java.util.List;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import painter.core.EnemyType;
import painter.core.Lang;
import painter.core.Paint;
import painter.core.Run;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Look;
import painter.game.Sfx;
import painter.game.arena.GuideLayer;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/**
 * Over the shop before a boss wave: who comes, the masterpiece to copy and the colours it needs,
 * ticked off against the tools carried, while there is still time to buy the missing ones.
 */
public final class BossNotice extends Stage {

  public BossNotice(Run run, WaveSpec boss) {
    Sfx.load(this);
    Sfx.play(this, "boss", 60);
    this.add(new Panel("panel", 0, 0, 660, 516));
    EnemyType who = boss.boss();
    this.add(new Label(Lang.t("boss.title", boss.number(), who.label()), 0, 216, Look.TEXT_BIG,
        Look.ENEMY).heading());

    Sprite master = new Sprite();
    master.addCostume("boss", Art.enemy(who.id()));
    master.setLayer(Layer.UI);
    master.disableHitbox();
    master.setSize(60);
    master.setPosition(-170, 92);
    this.add(master);

    // the original, as on the wall after the wave
    this.add(new Label(Lang.t("end.original"), 100, 179, 17, Look.MUTED));
    GuideLayer.original(this, boss.template(), 100, 87, 224, 126);
    painter.game.ui.FramedPainting.frame(this, "gold", 100, 150 - 63, 224, 126);
    this.add(new Label(Lang.t("boss.goal", Look.percent(boss.target())), 100, -3, 16, Look.INK).heading());

    this.add(new Label(Lang.t("boss.text." + who.id()), 0, -40, 17, Look.INK, TextAlign.CENTER, 600));

    // the colours of the copy: the wave's colours
    List<Paint> need = boss.colours();
    for (int i = 0; i < need.size(); i++) {
      Sprite splat = new Sprite();
      splat.addCostume("splat", Art.ui("splat"));
      splat.setLayer(Layer.UI);
      splat.disableHitbox();
      splat.setSize(50);
      splat.setTint(Look.of(need.get(i)));
      splat.setPosition((i - (need.size() - 1) / 2.0) * 110, -100);
      this.add(splat);
    }
    this.add(new Label(Lang.t(need.size() == 1 ? "boss.mono" : "boss.hintAll"), 0, -148, 16, Look.INK,
        TextAlign.CENTER, 560));
    this.add(new Label(Lang.t("boss.focus", run.stats().focusStressPerSecond()), 0, -178, 16, Look.ENEMY).heading());
    this.add(new Button(Lang.t("boss.ok"), 0, -219, 220, 42, "button", this::close));
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE || key == KeyCode.ENTER || key == KeyCode.SPACE) {
      this.close();
    }
  }
}
