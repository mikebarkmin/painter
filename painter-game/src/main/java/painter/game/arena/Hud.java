package painter.game.arena;

import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import painter.core.Commission;
import painter.core.Paint;
import painter.core.Run;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Look;
import painter.game.ui.Bar;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** The strip at the top of the arena: wave and time, the coverage bar with its target, money, health. */
final class Hud {

  private static final double BAR_LEFT = -170, BAR_WIDTH = 340, TOP = 250;

  private final ArenaStage arena;
  private final Label wave, time, score, commission, money, health, bossName;
  private final Bar fill, healthFill, bossFill, bossBack;
  private String shownTime = "", shownScore = "", shownCommission = "", shownMoney = "", shownHealth = "";

  Hud(ArenaStage arena) {
    this.arena = arena;
    WaveSpec spec = arena.wave();
    Stage s = arena;
    Panel strip = new Panel("panel_dark", 0, TOP - 6, 980, 64);
    strip.setTransparency(10);
    s.add(strip);
    this.wave = new Label("Wave " + spec.number() + (spec.isBoss() ? "  BOSS" : ""), -465, TOP + 2, Look.TEXT_BIG,
        spec.isBoss() ? Look.GOLD : Look.WHITE, TextAlign.LEFT, 0).heading();
    this.time = new Label("", -465, TOP - 22, Look.TEXT, Look.CANVAS, TextAlign.LEFT, 0);
    s.add(this.wave);
    s.add(this.time);

    s.add(new Bar(BAR_LEFT, TOP + 2, BAR_WIDTH, 20, new Color(20, 16, 30)));
    this.fill = new Bar(BAR_LEFT, TOP + 2, 0, 20, Look.of(arena.getRun().mainColor()));
    s.add(this.fill);
    Bar mark = new Bar(BAR_LEFT + spec.target() * BAR_WIDTH - 1.5, TOP + 2, 3, 28, Look.WHITE);
    s.add(mark);
    this.score = new Label("", 0, TOP + 5, Look.TEXT, Look.WHITE);
    s.add(this.score);
    this.commission = new Label("", 0, TOP - 22, Look.TEXT, Look.CANVAS);
    s.add(this.commission);

    this.money = new Label("", 440, TOP + 4, Look.TEXT_BIG, Look.GOLD, TextAlign.RIGHT, 0);
    s.add(this.money);
    Sprite drop = new Sprite();
    drop.addCostume("drop", Art.DROP);
    drop.setLayer(Layer.UI);
    drop.disableHitbox();
    drop.setPosition(458, TOP + 2);
    s.add(drop);
    s.add(new Bar(300, TOP - 22, 170, 12, new Color(20, 16, 30)));
    this.healthFill = new Bar(300, TOP - 22, 170, Look.SMALL, Look.BAD);
    s.add(this.healthFill);
    this.health = new Label("", 290, TOP - 20, Look.TEXT, Look.CANVAS, TextAlign.RIGHT, 0);
    s.add(this.health);

    this.bossBack = new Bar(-200, -252, 400, 14, new Color(20, 16, 30));
    this.bossFill = new Bar(-200, -252, 400, 14, Look.ENEMY);
    this.bossName = new Label("", 0, -232, Look.TEXT, Look.INK);
    s.add(this.bossBack);
    s.add(this.bossFill);
    s.add(this.bossName);
    this.bossBack.hide();
    this.bossFill.hide();
  }

  void update() {
    WaveSpec spec = this.arena.wave();
    Run run = this.arena.getRun();
    double left = Math.max(0, spec.duration() - this.arena.time());
    String t = String.format(java.util.Locale.ROOT, "%d:%02d left", (int) left / 60, (int) left % 60);
    if (!t.equals(this.shownTime)) {
      this.time.showText(t);
      this.time.setTextColor(left < 10 ? Look.BAD : Look.CANVAS);
      this.shownTime = t;
    }
    double score = spec.score(this.arena.grid());
    this.fill.setLength(Math.min(1, score) * BAR_WIDTH);
    Paint dominant = this.arena.grid().dominant();
    if (dominant != null) {
      this.fill.setTint(score >= spec.target() ? Look.GOOD : Look.of(dominant));
    }
    String sc = (spec.isBoss() ? "Copy " : "Painted ") + Look.percent(score) + "  /  " + Look.percent(spec.target());
    if (!sc.equals(this.shownScore)) {
      this.score.showText(sc);
      this.shownScore = sc;
    }
    String c;
    if (spec.isBoss()) {
      c = "Copy \"" + spec.template().name() + "\" - follow the guide on the floor";
    } else if (spec.commission() != null) {
      Commission com = spec.commission();
      c = "Client: " + com.description() + "  " + Look.percent(com.progress(this.arena.grid())) + (com.met(
          this.arena.grid()) ? "  done" : "");
    } else {
      c = "Paint the floor before time runs out";
    }
    if (!c.equals(this.shownCommission)) {
      this.commission.showText(c);
      this.shownCommission = c;
    }
    String m = String.valueOf(run.money() + this.arena.collected());
    if (!m.equals(this.shownMoney)) {
      this.money.showText(m);
      this.shownMoney = m;
    }
    this.healthFill.setLength(170 * run.health() / run.stats().maxHealth);
    String h = (int) Math.ceil(run.health()) + " / " + (int) run.stats().maxHealth;
    if (!h.equals(this.shownHealth)) {
      this.health.showText(h);
      this.shownHealth = h;
    }
    Enemy boss = this.arena.boss();
    if (boss != null && !boss.isDead()) {
      this.bossBack.show();
      this.bossFill.setLength(400 * boss.healthShare());
      this.bossName.showText(boss.type().label);
    } else {
      this.bossBack.hide();
      this.bossFill.setLength(0);
      this.bossName.showText("");
    }
  }
}
