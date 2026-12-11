package painter.game.arena;

import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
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

/**
 * The arena's heads-up display, drawn like the rest of the art: cream cards with a thick outline.
 * Left: the wave on a paint splat and the time on a stopwatch. Middle: the painted share as a strip
 * of the colours actually on the floor, with a pin at the goal, and the client's wish on a taped
 * note. Right: health in a paint tube bar and the paint drops carried. Bottom: the boss.
 */
final class Hud {

  /** The middle of the top row of cards, and how tall they are: two rows of content each. */
  private static final double TOP = 228, CARD_H = 76;
  private static final double TRACK_LEFT = -118, TRACK_WIDTH = 318, TRACK_H = 22, TRACK_Y = TOP + 10;
  /** The order the colours are stacked in the strip, like a colour wheel. */
  private static final Paint[] STRIP = {Paint.RED, Paint.ORANGE, Paint.YELLOW, Paint.GREEN, Paint.BLUE, Paint.PURPLE,
      Paint.MUD};
  private static final double HEALTH_LEFT = 300, HEALTH_WIDTH = 150;

  private final ArenaStage arena;
  private final Label time, percent, note, money, health, bossName;
  private final Sprite stopwatch;
  private final Bar[] strip = new Bar[STRIP.length];
  private final Bar accuracy, healthFill, bossFill;
  private final Sprite ring, noteCard, noteTape;
  private final Sprite[] bossParts;
  private String shownTime = "", shownPercent = "", shownNote = null, shownMoney = "", shownHealth = "";
  private boolean goalReached;
  private double cheer;

  Hud(ArenaStage arena) {
    this.arena = arena;
    WaveSpec spec = arena.wave();
    Run run = arena.getRun();
    Color main = spec.isBoss() ? Look.ENEMY : Look.of(run.mainColor());

    // left: the wave number on a splat; beside it "Wave" and the time on a stopwatch
    arena.add(new Panel("card", -347, TOP, 226, CARD_H).withSlice(22));
    Sprite splat = icon("splat", -418, TOP, 64);
    splat.setTint(main);
    arena.add(splat);
    boolean dark = !spec.isBoss() && run.mainColor() == Paint.YELLOW;
    arena.add(new Label(String.valueOf(spec.number()), -419, TOP + 2, 30, dark ? Look.INK : Look.WHITE).heading());
    arena.add(new Label(spec.isBoss() ? "BOSS WAVE" : "WAVE", -382, TOP + 17, 17, spec.isBoss() ? Look.ENEMY : Look.INK,
        TextAlign.LEFT, 0).heading());
    this.stopwatch = icon("stopwatch", -370, TOP - 13, 62);
    arena.add(this.stopwatch);
    this.time = new Label("", -353, TOP - 10, 26, Look.INK, TextAlign.LEFT, 0).heading();
    arena.add(this.time);

    // middle: how much is painted, as a strip of the colours on the floor, and the goal under its pin
    arena.add(new Panel("card", 24, TOP, 450, CARD_H).withSlice(22));
    this.percent = new Label("", -134, TOP + 10, 30, Look.INK, TextAlign.RIGHT, 0).heading();
    arena.add(this.percent);
    arena.add(new Label(spec.isBoss() ? "copied" : "painted", -160, TOP - 16, 15, Look.INK));
    arena.add(new Bar(TRACK_LEFT, TRACK_Y, TRACK_WIDTH, TRACK_H, Look.WHITE, "track", 12));
    for (int i = 0; i < STRIP.length; i++) {
      this.strip[i] = new Bar(TRACK_LEFT + 4, TRACK_Y, 0, TRACK_H - 8, Look.of(STRIP[i]));
      arena.add(this.strip[i]);
    }
    this.accuracy = new Bar(TRACK_LEFT + 3, TRACK_Y, 0, TRACK_H - 6, Look.GOOD, "pill", 12);
    arena.add(this.accuracy);
    this.ring = new Bar(TRACK_LEFT - 3, TRACK_Y, TRACK_WIDTH + 6, TRACK_H + 6, Look.GOLD, "track_ring", 12);
    this.ring.hide();
    arena.add(this.ring);
    double goalX = TRACK_LEFT + 4 + (TRACK_WIDTH - 8) * spec.target();
    arena.add(icon("pin", goalX + 4, TRACK_Y + 16, 70));
    arena.add(new Label("goal " + Look.percent(spec.target()), goalX, TOP - 16, 16, Look.INK).heading());

    // under it: the client's wish on a taped note
    this.noteCard = new Panel("card", 24, TOP - 62, 420, 32).withSlice(14);
    this.noteTape = icon("tape", -150, TOP - 50, 55);
    this.noteTape.setDirection(80);
    this.note = new Label("", 24, TOP - 60, 16, Look.INK);
    arena.add(this.noteCard);
    arena.add(this.noteTape);
    arena.add(this.note);

    // right: health on the top row, paint drops on the bottom row
    arena.add(new Panel("card", 364, TOP, 200, CARD_H).withSlice(22));
    arena.add(icon("heart", 284, TOP + 15, 60));
    arena.add(new Bar(HEALTH_LEFT, TOP + 14, HEALTH_WIDTH, 20, Look.WHITE, "track", 12));
    this.healthFill = new Bar(HEALTH_LEFT + 3, TOP + 14, HEALTH_WIDTH - 6, 14, Look.BAD, "pill", 12);
    arena.add(this.healthFill);
    this.health = new Label("", HEALTH_LEFT + HEALTH_WIDTH / 2, TOP + 16, 14, Look.WHITE);
    arena.add(this.health);
    Sprite drop = icon(null, 284, TOP - 15, 95);
    drop.addCostume("drop", Art.DROP);
    arena.add(drop);
    this.money = new Label("", 300, TOP - 12, 24, Look.INK, TextAlign.LEFT, 0).heading();
    arena.add(this.money);

    // bottom: the boss
    Panel bossCard = new Panel("card", 0, -240, 440, 48).withSlice(18);
    Sprite bossIcon = icon("skull_mop", -196, -240, 80);
    Bar bossTrack = new Bar(-170, -246, 370, 16, Look.WHITE, "track", 12);
    this.bossFill = new Bar(-168, -246, 366, 11, Look.ENEMY, "pill", 12);
    this.bossName = new Label("", 15, -228, 15, Look.INK).heading();
    this.bossParts = new Sprite[] {bossCard, bossIcon, bossTrack, this.bossFill};
    for (Sprite s : this.bossParts) {
      arena.add(s);
      s.hide();
    }
    arena.add(this.bossName);
  }

  private static Sprite icon(String name, double x, double y, double size) {
    Sprite s = new Sprite();
    if (name != null) {
      s.addCostume(name, Art.ui(name));
    }
    s.setLayer(Layer.UI);
    s.disableHitbox();
    s.setPosition(x, y);
    s.setSize(size);
    return s;
  }

  private static void show(Sprite s, boolean visible) {
    if (visible) {
      s.show();
    } else {
      s.hide();
    }
  }

  void update() {
    WaveSpec spec = this.arena.wave();
    Run run = this.arena.getRun();
    double left = Math.max(0, spec.duration() - this.arena.time());
    String t = String.format(Locale.ROOT, "%d:%02d", (int) left / 60, (int) left % 60);
    if (!t.equals(this.shownTime)) {
      this.time.showText(t);
      this.time.setTextColor(left < 10 ? Look.BAD : Look.INK);
      this.shownTime = t;
    }
    // the stopwatch ticks in the last ten seconds
    this.stopwatch.setSize(85 * (left < 10 ? 1 + 0.12 * Math.max(0, Math.sin(this.arena.time() * Math.PI * 2)) : 1));

    double score = spec.score(this.arena.grid());
    double inside = TRACK_WIDTH - 8;
    if (spec.isBoss()) {
      this.accuracy.setLength(Math.min(1, score) * (TRACK_WIDTH - 6));
    } else {
      double[] shares = this.arena.grid().shares();
      double x = TRACK_LEFT + 4;
      for (int i = 0; i < STRIP.length; i++) {
        double w = Math.min(inside - (x - TRACK_LEFT - 4), shares[STRIP[i].mask] * inside);
        this.strip[i].moveTo(x, TRACK_Y);
        this.strip[i].setLength(w);
        x += Math.max(0, w);
      }
    }
    String p = Look.percent(score);
    if (!p.equals(this.shownPercent)) {
      this.percent.showText(p);
      this.shownPercent = p;
    }
    boolean reached = score >= spec.target();
    if (reached && !this.goalReached) {
      this.cheer = 1;
      painter.game.Sfx.play(this.arena, "wave_won", 45);
      this.arena.goalReached();
    }
    this.goalReached = reached;
    show(this.ring, reached);
    this.percent.setTextColor(reached ? Look.GOOD : Look.INK);
    this.cheer *= 0.94;
    this.percent.setTextSize(30 * (1 + 0.35 * this.cheer));

    String c;
    if (spec.isBoss()) {
      c = "Copy \"" + spec.template().name() + "\" - follow the guide on the floor";
    } else if (spec.commission() != null) {
      Commission com = spec.commission();
      c = "Client: " + com.description() + "   " + Look.percent(com.progress(this.arena.grid()))
          + (com.met(this.arena.grid()) ? "  - done!" : "");
    } else {
      c = "";
    }
    if (!c.equals(this.shownNote)) {
      this.note.showText(c);
      show(this.noteCard, !c.isEmpty());
      show(this.noteTape, !c.isEmpty());
      this.shownNote = c;
    }

    // the note fades when the painter walks under it
    PainterSprite p0 = this.arena.painter();
    double fade = p0.getY() > 120 && Math.abs(p0.getX() - 24) < 230 ? 65 : 0;
    this.noteCard.setTransparency(fade);
    this.noteTape.setTransparency(fade);
    this.note.setTextColor(fade > 0 ? Look.lighter(Look.INK, 0.6) : Look.INK);

    String m = String.valueOf(run.money() + this.arena.collected());
    if (!m.equals(this.shownMoney)) {
      this.money.showText(m);
      this.shownMoney = m;
    }
    this.healthFill.setLength((HEALTH_WIDTH - 6) * run.health() / run.stats().maxHealth);
    String h = (int) Math.ceil(run.health()) + " / " + (int) run.stats().maxHealth;
    if (!h.equals(this.shownHealth)) {
      this.health.showText(h);
      this.shownHealth = h;
    }

    Enemy boss = this.arena.boss();
    boolean fighting = boss != null && !boss.isDead();
    for (Sprite s : this.bossParts) {
      show(s, fighting);
    }
    if (fighting) {
      this.bossFill.setLength(366 * boss.healthShare());
      this.bossName.showText(boss.type().label);
    } else {
      this.bossFill.setLength(0);
      this.bossName.showText("");
    }
  }
}
