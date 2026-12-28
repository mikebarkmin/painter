package painter.game.arena;

import painter.core.Lang;
import java.util.Locale;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import painter.core.CopyHints;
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
 * of the colours actually on the floor, with a pin at the goal, and on boss waves a hint on a
 * note. Right: health in a paint tube bar and the paint drops carried. Bottom: the boss.
 */
final class Hud {

  /** The middle of the top row of cards, and how tall they are: two rows of content each. */
  private static final double TOP = 222, CARD_H = 76;
  private static final double TRACK_LEFT = -100, TRACK_WIDTH = 328, TRACK_H = 22, TRACK_Y = TOP + 10;
  /** The order the colours are stacked in the strip, like a colour wheel. */
  private static final Paint[] STRIP = {Paint.RED, Paint.ORANGE, Paint.YELLOW, Paint.GREEN, Paint.BLUE, Paint.PURPLE,
      Paint.MUD};
  private static final double COMMISSION_WIDTH = 164;
  private static final double HEALTH_LEFT = 300, HEALTH_WIDTH = 150;

  private final ArenaStage arena;
  private final Label time, percent, goal, note, money, health, bossName;
  private final Sprite stopwatch;
  private final Bar[] strip = new Bar[STRIP.length];
  private final Bar accuracy, healthFill, bossFill;
  private final Sprite ring, noteCard, noteTape;
  private final Sprite[] bossParts;
  /** Bottom left: the colours carried, the one picked with E big. */
  private final java.util.List<Paint> colours;
  private final java.util.List<Sprite> paletteSplats = new java.util.ArrayList<>();
  private final java.util.List<Label> colourProgress = new java.util.ArrayList<>();
  private final CopyHints hints = new CopyHints();
  private Bar weakest;
  private Paint shownPick;
  private boolean paletteShown;
  private double noteHalf;
  /** The hint to hold the mouse button, until it is held. */
  private Panel holdCard;
  private Label holdLabel, blot, focusStatus;
  private boolean showingFocus;
  private Label copied;
  private int shownRegions = -1;
  private int blotWait = -1;
  /** Every text of the HUD: they cannot fade, so they go halfway through the end of a wave. */
  private final java.util.List<Label> labels = new java.util.ArrayList<>();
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
    this.put(new Label(String.valueOf(spec.number()), -419, TOP + 2, 30, dark ? Look.INK : Look.WHITE).heading());
    this.put(new Label(Lang.t(spec.isBoss() ? "hud.boss" : run.isEndless() ? "hud.endless" : "hud.wave"), -382, TOP + 17, 17, spec.isBoss() ? Look.ENEMY : Look.INK,
        TextAlign.LEFT, 0).heading());
    this.stopwatch = icon("stopwatch", -370, TOP - 13, 62);
    arena.add(this.stopwatch);
    this.time = new Label("", -353, TOP - 10, 26, Look.INK, TextAlign.LEFT, 0).heading();
    this.put(this.time);

    // middle: how much is painted, as a strip of the colours on the floor, and the goal under its pin
    arena.add(new Panel("card", 24, TOP, 450, CARD_H).withSlice(22));
    this.percent = new Label("", -116, TOP + 10, 30, Look.INK, TextAlign.RIGHT, 0).heading();
    this.put(this.percent);
    if (spec.isBoss()) {
      // how many regions of the copy are finished (locked)
      this.copied = new Label("", -182, TOP - 16, 15, Look.INK, TextAlign.LEFT, 0);
      this.put(this.copied);
    } else {
      this.put(new Label(Lang.t("hud.painted"), -150, TOP - 16, 16, Look.INK));
    }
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
    this.goal = new Label(Lang.t("hud.goal", Look.goal(spec.target())), Math.clamp(goalX, -36, 179), TOP - 16, 16, Look.INK).heading();
    this.put(this.goal);

    // under it: a note (on boss waves, a hint for the copy)
    double noteW = spec.isBoss() ? 330 : 420;
    this.noteHalf = noteW / 2;
    this.noteCard = new Panel("card", 24, TOP - 62, noteW, 32).withSlice(14);
    this.noteTape = icon("tape", 24 - noteW / 2 + 24, TOP - 50, 55);
    this.noteTape.setDirection(80);
    this.noteTape.hide();
    this.noteCard.hide();
    this.note = new Label("", 24, TOP - 60, 16, Look.INK);
    arena.add(this.noteCard);
    arena.add(this.noteTape);
    this.put(this.note);

    // right: stress on the top row (it fills up), paint drops on the bottom row
    arena.add(new Panel("card", 364, TOP, 200, CARD_H).withSlice(22));
    arena.add(icon("stress", 284, TOP + 15, 60));
    arena.add(new Bar(HEALTH_LEFT, TOP + 14, HEALTH_WIDTH, 20, Look.WHITE, "track", 12));
    this.healthFill = new Bar(HEALTH_LEFT + 3, TOP + 14, 0, 14, Look.STRESS, "pill", 12);
    arena.add(this.healthFill);
    this.health = new Label("", HEALTH_LEFT + HEALTH_WIDTH / 2, TOP + 15, 14, Look.WHITE).heading();
    this.put(this.health);
    if (spec.isBoss()) {
      this.money = null;
      this.focusStatus = new Label(Lang.t("hud.inspect"), 281, TOP - 12, 15, Look.INK, TextAlign.LEFT, 0).heading();
      this.put(this.focusStatus);
    } else {
      Sprite drop = icon(null, 284, TOP - 15, 95);
      drop.addCostume("drop", Art.DROP);
      arena.add(drop);
      this.money = new Label("", 300, TOP - 12, 24, Look.INK, TextAlign.LEFT, 0).heading();
      this.put(this.money);
    }
    if (run.items().contains(painter.core.ItemType.BLOTTING_PAPER)) {
      this.blot = new Label("", 447, TOP - 12, 15, Look.INK, TextAlign.RIGHT, 0).heading();
      this.put(this.blot);
    }

    // bottom: the boss
    Panel bossCard = new Panel("card", 0, -236, 440, 48).withSlice(18);
    Sprite bossIcon = icon("skull_mop", -196, -236, 80);
    Bar bossTrack = new Bar(-170, -242, 370, 16, Look.WHITE, "track", 12);
    this.bossFill = new Bar(-168, -242, 366, 11, Look.ENEMY, "pill", 12);
    this.bossName = new Label("", 15, -224, 15, Look.INK).heading();
    this.bossParts = new Sprite[] {bossCard, bossIcon, bossTrack, this.bossFill};
    for (Sprite s : this.bossParts) {
      arena.add(s);
      s.hide();
    }
    this.put(this.bossName);

    // bottom left: the palette, when there is a colour to pick
    this.colours = arena.getRun().waveColours();
    if (spec.isBoss()) {
      double left = -464, w = 56 * (this.colours.size() + 1) + 10;
      arena.add(new Panel("card", left + w / 2, -220, w, 80).withSlice(18));
      for (int i = 0; i <= this.colours.size(); i++) {
        double x = left + 33 + i * 56;
        // the colours, then white: its share is how clean the white of the copy is
        Paint colour = i < this.colours.size() ? this.colours.get(i) : Paint.WHITE;
        Sprite blob = icon("splat", x + 6, -207, 32);
        blob.setTint(Look.of(colour));
        arena.add(blob);
        this.paletteSplats.add(blob);
        this.put(new Label(colour == Paint.WHITE ? "4" : Integer.toString(java.util.List.of(Paint.PRIMARIES).indexOf(colour) + 1),
            x - 17, -204, 14, Look.INK).heading());
        Label share = new Label("", x, -234, 16, Look.INK).heading();
        this.put(share);
        this.colourProgress.add(share);
      }
      this.weakest = new Bar(left, -244, 32, 3, Look.GOLD);
      this.weakest.hide();
      arena.add(this.weakest);
      this.paletteShown = true;
      this.shownPick = Paint.MUD;
    } else {
      // the wave's colours and white, always: white clears mistakes
      double w = (this.colours.size() + 1) * 50 + 86, left = -464, y = -229;
      arena.add(new Panel("card", left + w / 2, y, w, 62).withSlice(18));
      for (int i = 0; i <= this.colours.size(); i++) {
        Paint c = i < this.colours.size() ? this.colours.get(i) : Paint.WHITE;
        double x = left + 32 + i * 50;
        Sprite blob = icon("splat", x, y + 2, 48);
        blob.setTint(Look.of(c));
        arena.add(blob);
        this.paletteSplats.add(blob);
      }
      this.put(new Label(Lang.t("hud.pickAll"), left + w - 44, y + 1, 14, Look.MUTED));
      this.paletteShown = true;
      this.shownPick = Paint.MUD; // nothing shown yet: the first update draws the pick
    }

    // bottom right: the client's commission, on a normal wave
    this.commission = run.commission();
    if (this.commission != null) {
      double cx = 346, cy = -213, left = cx - 64;
      double headingY = cy + 29, barY = cy + 12;
      arena.add(new Panel("card", cx, cy, 236, 94).withSlice(18));
      Sprite jobSplat = icon("splat", cx - 88, cy + 2, 40);
      jobSplat.setTint(Look.of(this.commission.colour()));
      arena.add(jobSplat);
      this.put(new Label(Lang.t("hud.commission"), left, headingY, 14, Look.INK, TextAlign.LEFT, 0).heading());
      this.commissionTick = new Label("", left + COMMISSION_WIDTH, headingY, 14, Look.POSITIVE, TextAlign.RIGHT, 0).heading();
      // Keep the meter beside the splat, independent of how many lines the job takes.
      arena.add(new Bar(left, barY, COMMISSION_WIDTH, 14, Look.WHITE, "track", 12));
      this.commissionFill = new Bar(left + 2, barY, 0, 10, Look.of(this.commission.colour()), "pill", 12);
      arena.add(this.commissionFill);
      this.put(new Label(this.commission.text(), left, cy - 5, 14, Look.INK, TextAlign.LEFT, COMMISSION_WIDTH));
      this.put(this.commissionTick);
    }

    // bottom: how to paint, in the first waves, until the button first goes down
    if (spec.number() <= 3) {
      this.holdCard = new Panel("card", 0, -229, 440, 44).withSlice(16);
      arena.add(this.holdCard);
      this.holdLabel = new Label(Lang.t("hud.hold"), 0, -227, 16, Look.INK).heading();
      this.put(this.holdLabel);
    }
  }

  /** Shows the colour picked: its splat grows, the others fade; with every colour (right button) all are full. */
  private void updatePalette() {
    Paint picked = this.arena.picked();
    if (!this.paletteShown || picked == this.shownPick) {
      return;
    }
    for (int i = 0; i < this.paletteSplats.size(); i++) {
      Paint here = i < this.colours.size() ? this.colours.get(i) : Paint.WHITE;
      // every colour at once (right button) is every colour but white
      boolean on = picked == null ? here != Paint.WHITE : picked == here;
      Sprite splat = this.paletteSplats.get(i);
      boolean selected = picked != null && on;
      splat.setSize(this.arena.wave().isBoss() ? (selected ? 37 : 29) : (selected ? 48 : 34));
      splat.setTransparency(on ? 0 : 32);
    }
    this.shownPick = picked;
  }

  /** The client's job on this wave, or null; its bar, and a mark when met. */
  private final painter.core.Commission commission;
  private Bar commissionFill;
  private Label commissionTick;
  private boolean commissionMet;

  /** Fills the commission's bar; when it is met, it turns gold and the arena cheers once. */
  private void updateCommission() {
    if (this.commission == null || this.arena.ticks() % 10 != 0) {
      return;
    }
    double done = this.commission.progress(this.arena.grid(), this.arena::kills);
    this.commissionFill.setLength((COMMISSION_WIDTH - 4) * done);
    boolean met = done >= 1;
    if (met != this.commissionMet) {
      this.commissionMet = met;
      this.commissionFill.setTint(met ? Look.GOLD : Look.of(this.commission.colour()));
      this.commissionTick.showText(met ? "+" + this.commission.reward() : "");
      if (met) {
        this.arena.commissionMet();
      }
    }
  }

  private void put(Label label) {
    this.arena.add(label);
    this.labels.add(label);
  }

  /** The end of a wave fades the HUD's pictures (ArenaStage); its texts go halfway. */
  void fade(double amount) {
    if (amount > 0.4) {
      this.labels.forEach(Label::hide);
    }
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
    this.updatePalette();
    this.updateCommission();
    if (this.blot != null) {
      int wait = this.arena.effects.blotWait(this.arena.time());
      if (wait != this.blotWait) {
        this.blotWait = wait;
        this.blot.showText(wait == 0 ? Lang.t("hud.blot") : "B  " + wait + " s");
      }
    }
    if (this.holdCard != null && this.arena.isPainting()) {
      this.holdCard.remove();
      this.holdLabel.hide();
      this.labels.remove(this.holdLabel);
      this.holdCard = null;
    }
    WaveSpec spec = this.arena.wave();
    Run run = this.arena.getRun();
    double left = Math.max(0, spec.duration() - this.arena.time());
    String t = String.format(Locale.ROOT, "%d:%02d", (int) left / 60, (int) left % 60);
    if (!t.equals(this.shownTime)) {
      this.time.showText(t);
      this.time.setTextColor(left < 10 ? Look.NEGATIVE : Look.INK);
      this.shownTime = t;
    }
    // the stopwatch ticks in the last ten seconds
    this.stopwatch.setSize(85 * (left < 10 ? 1 + 0.12 * Math.max(0, Math.sin(this.arena.time() * Math.PI * 2)) : 1));

    double score;
    String suggestion = "";
    if (spec.isBoss()) {
      int done = this.arena.finishedRegions().size();
      if (done != this.shownRegions) {
        this.shownRegions = done;
        this.copied.showText(Lang.t("hud.regions", done, this.arena.grid().regions()));
        this.copied.setTextColor(done > 0 ? Look.POSITIVE : Look.INK);
      }
      var progress = spec.template().progress(this.arena.grid());
      score = progress.score();
      Paint weak = progress.weakest();
      if (weak == null) {
        this.weakest.hide();
      } else {
        this.weakest.moveTo(this.colourProgress.get(this.colours.indexOf(weak)).getX() - 16, -244);
      }
      if (!this.arena.isOver()) {
        suggestion = this.hints.update(this.arena.time(), progress, spec.target(), this.arena.picked());
      }
      for (int i = 0; i < this.colourProgress.size(); i++) {
        boolean white = i == this.colours.size();
        double share = white ? progress.clean() : progress.colours().get(this.colours.get(i));
        Label label = this.colourProgress.get(i);
        label.showText(Look.percent(share));
        label.setTextColor(share >= 0.95 ? Look.POSITIVE : Look.INK);
      }
    } else {
      score = spec.score(this.arena.grid());
    }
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
    String p = Look.progress(score, spec.target());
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
    if (reached != this.goalReached) {
      this.goal.showText(Lang.t(reached ? "hud.reached" : "hud.goal", Look.goal(spec.target())));
    }
    this.goalReached = reached;
    show(this.ring, reached);
    this.percent.setTextColor(reached ? Look.POSITIVE : Look.INK);
    this.cheer *= 0.94;
    this.percent.setTextSize(p.length() > 4 ? 16 : 26 * (1 + 0.12 * this.cheer));

    String c = spec.isBoss() ? suggestion : "";
    if (!c.equals(this.shownNote)) {
      this.note.showText(c);
      show(this.noteCard, !c.isEmpty());
      show(this.noteTape, !spec.isBoss() && !c.isEmpty());
      this.shownNote = c;
    }

    // the note fades when the painter walks under it
    PainterSprite p0 = this.arena.painter();
    // the HUD is on the screen, the painter in the world: compare where the camera shows them
    double sx = this.arena.getCamera().toScreenX(p0.getX()), sy = this.arena.getCamera().toScreenY(p0.getY());
    double fade = sy > 120 && Math.abs(sx - 24) < this.noteHalf + 20 ? 65 : 0;
    this.noteCard.setTransparency(fade);
    this.noteTape.setTransparency(fade);
    this.note.setTextColor(fade > 0 ? Look.lighter(Look.INK, 0.6) : Look.INK);

    String m = String.valueOf(run.money() + this.arena.collected());
    if (this.money != null && !m.equals(this.shownMoney)) {
      this.money.showText(m);
      this.shownMoney = m;
    }
    boolean focusing = !this.arena.isOver() && this.arena.grid().focus() != null;
    if (this.focusStatus != null && this.showingFocus != focusing) {
      this.showingFocus = focusing;
      this.focusStatus.showText(focusing ? Lang.t("hud.focus", run.stats().focusStressPerSecond()) : Lang.t("hud.inspect"));
      this.focusStatus.setTextColor(focusing ? Look.ENEMY : Look.INK);
    }
    this.healthFill.setLength((HEALTH_WIDTH - 6) * run.stressShare());
    String stress = spec.isBoss() ? String.format(Locale.ROOT, "%.1f", Math.floor(run.stress() * 10 + 1e-8) / 10)
        : String.valueOf((int) Math.floor(run.stress() + 1e-9));
    String h = stress + " / " + (int) run.stats().maxHealth;
    if (!h.equals(this.shownHealth)) {
      this.health.showText(h);
      this.shownHealth = h;
    }

    Enemy boss = this.arena.boss();
    boolean fighting = boss != null && !boss.isDead(), beaten = boss != null && boss.isDead();
    for (Sprite s : this.bossParts) {
      show(s, fighting || beaten);
    }
    if (fighting) {
      this.bossFill.setLength(366 * boss.healthShare());
      this.bossName.showText(boss.type().label());
    } else if (beaten) {
      this.bossFill.setLength(0);
      this.bossName.showText(Lang.t("hud.bossBeaten", boss.type().label()));
    } else {
      this.bossFill.setLength(0);
      this.bossName.showText("");
    }
  }
}
