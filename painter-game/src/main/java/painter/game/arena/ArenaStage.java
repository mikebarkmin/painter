package painter.game.arena;

import painter.core.Lang;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pixels;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.core.EnemyType;
import painter.core.FrameTier;
import painter.core.Paint;
import painter.core.Template;
import painter.core.PaintGrid;
import painter.core.Run;
import painter.core.WaveEffects;
import painter.core.Titles;
import painter.core.Tool;
import painter.core.WaveResult;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Main;
import painter.game.Session;
import painter.game.Sfx;
import painter.game.screens.WaveEndStage;

/**
 * One wave. The floor is a {@link PaintGrid} shown by a {@link PaintLayer}; when the time is up the
 * floor dries, is judged against the wave's target and hung in the gallery as a painting.
 */
public final class ArenaStage extends Stage {

  /** The arena's floor in world pixels: a bit bigger than the window, the camera follows the painter. */
  public static final double W = 1152, H = 648, HW = W / 2, HH = H / 2;
  /** The floor's cells: 160 by 90 of them, whatever the arena's size. */
  public static final double CELL = W / 160;
  /**
   * How far the camera may look past the floor's edges. At the top and bottom it is the height of
   * the HUD's cards there, so they cover the border, not the floor.
   */
  private static final double MARGIN_TOP = 96, MARGIN_SIDE = 40, MARGIN_BOTTOM = 64;

  private final Run run;
  private final WaveSpec wave;
  private final PaintGrid grid = new PaintGrid(160, 90, CELL);
  private final PaintLayer paint;
  private final GuideLayer guide;
  private final PainterSprite painter;
  private final List<Enemy> enemies = new ArrayList<>();
  private final Random rnd;
  private final double[] spawnClock;
  private final Hud hud;
  private Enemy boss;
  /** The colour picked with E and Q: its tools paint while the left button is held. */
  private Paint selected;
  final WaveEffects effects;
  private double time;
  private int ticks;
  /** Cleaners taken out this wave by each primary (index in Paint.PRIMARIES), for commissions. */
  private final int[] kills = new int[3];
  private double collected;
  private boolean over;
  /** On a boss wave: mistakes on the floor and the map of the copy. */
  private CopyCheck copyCheck;
  /** For a client who wants the corners: the corners marked on the floor. */
  /** Whether the painter was hit in this wave. */
  private boolean hurt;
  private double shake;
  /** How strongly the hurt shader shows, 0 to 1: a hit sets it, it fades. */
  private double hurtFlash;
  private final org.openpatch.scratch.Shader hurtShader;
  /**
   * Seconds the camera takes at the end of a wave to ease out until the floor has the size and
   * place of the painting on the wall of WaveEndStage, which then crossfades in around it.
   */
  private static final double OUTRO = 1.1;
  /** The wave's result while the camera eases out; null before the end and once handed on. */
  private WaveResult ending;
  /** At the end of a wave, while the drops left fly to the painter. */
  private boolean gathering;
  private double gatherTime;
  /** The wave's painting, taken when it ends, and the thread writing its file meanwhile. */
  private Gallery.Painting painting;
  private Thread saving;
  private boolean endingFell;
  private double endingScore, outro, outroX, outroY;
  /** Where the camera looks, before the shake: it follows the painter. */
  private double lookX, lookY;
  /** On a boss wave: the finished regions of the copy. */
  private Outlines outlines;
  /** On a boss wave: the regions of the copy finished now, and those cheered for already. */
  private java.util.Set<Integer> finished = java.util.Set.of();
  private final java.util.Set<Integer> cheered = new java.util.HashSet<>();
  private RegionShapes shapes;
  /** At the end of a wave, while the floor is redrawn as a finished painting. */
  private Varnish varnish;
  /** Focus makes the painter sweat: when the next bead flies, and to which side. */
  private double nextSweat;
  private int sweatSide = 1;

  public ArenaStage(Run run) {
    this.run = run;
    this.effects = new WaveEffects(run);
    this.effects.prepare(this.grid);
    this.selected = run.waveColours().get(0);
    Session.profile.seeRun(run);
    this.wave = run.currentWave();
    this.rnd = new Random(run.seed() * 31 + this.wave.number());
    Sfx.load(this);
    Sfx.arenaMusic(this.wave);
    Sfx.play(this, "wave_start", 60);
    // the floor lies in the world (its border around it), and so does the paint on it
    this.usePensInWorld((int) W, (int) H);
    this.setColor(Look.STUDIO);
    this.addBackdrop("floor", Art.floor(Art.FLOORS[(this.wave.number() - 1) / 5 % Art.FLOORS.length]));
    this.paint = new PaintLayer(this, this.grid);
    this.guide = new GuideLayer(this, Layer.BACKGROUND);
    if (this.wave.isBoss()) {
      this.guide.draw(this.wave.template(), -HW, HH, W, H, 0.78, this.selected);
      this.copyCheck = new CopyCheck(this, this.grid, this.wave.template());
      this.shapes = new RegionShapes(this.grid, this.wave.template());
      this.outlines = new Outlines(this, this.grid, this.wave.template(), this.shapes);
      this.paint.setCopy(this.outlines, this.shapes);
    }
    // the hurt shader: on the world (the HUD stays clear), off until the painter is hit
    this.hurtShader = this.getShaders().add("hurt", "assets/shaders/hurt.frag");
    this.getShaders().deactivate("hurt");
    this.painter = new PainterSprite(this);
    this.add(this.painter);
    if (this.effects.mirrored()) {
      Sprite reflection = new Sprite() {
        @Override
        public void run() {
          this.setPosition(-painter.getX(), -painter.getY());
          this.setDirection(painter.getDirection() + 180);
        }
      };
      reflection.disableHitbox();
      reflection.setTransparency(47);
      this.add(reflection);
      Body twin = new Body(this, reflection, Art.character(run.character().id), 80, 3.2, 5);
      twin.setTint(Look.CALM);
      twin.place();
    }
    this.painter.placeBody();
    List<Tool> tools = run.tools();
    for (int i = 0; i < tools.size(); i++) {
      this.add(new ToolMount(this, tools.get(i), i, tools.size()));
    }
    this.spawnClock = new double[this.wave.spawns().size()];
    // the end of a wave shrinks the floor to the painting on the wall, a third of its size
    this.getCamera().setZoomLimit(10, 200);
    this.lookX = this.followX();
    this.lookY = this.followY();
    this.getCamera().setPosition(this.lookX, this.lookY);
    this.hud = new Hud(this);
  }

  public Run getRun() {
    return this.run;
  }

  public WaveSpec wave() {
    return this.wave;
  }

  public PaintGrid grid() {
    return this.grid;
  }

  public PainterSprite painter() {
    return this.painter;
  }

  public Random random() {
    return this.rnd;
  }

  public double time() {
    return this.time;
  }

  boolean precise() {
    return this.isKeyPressed(KeyCode.SHIFT);
  }

  /**
   * Whether Shift trades speed and splash size for control: on ordinary waves. Boss focus costs
   * stress and nothing else.
   */
  boolean steadying() {
    return this.precise() && !this.wave.isBoss();
  }

  /** The regions of the copy painted well enough now (they can be undone). */
  java.util.Set<Integer> finishedRegions() {
    return this.finished;
  }

  /** A region of the copy is finished for the first time: a cheer. */
  private void regionFinished(int region) {
    painter.core.Template.Area a = this.wave.template().areas().get(region);
    double x = -HW + (a.x0() + a.x1()) / 2 * W, y = HH - (a.y0() + a.y1()) / 2 * H;
    Sfx.play(this, "frame", 70);
    this.burst(x, y, Look.GOLD, 16, 240);
    this.shake(4);
  }

  public boolean isPainting() {
    return !this.over && (Session.settings.autoPaint() || Session.previewAllColours
        || this.isMouseDown(MouseCode.LEFT) || this.isMouseDown(MouseCode.RIGHT));
  }

  public boolean isOver() {
    return this.over;
  }

  /**
   * The colour whose tools paint: the one picked with E and Q, or null for every colour while
   * the right mouse button is held outside boss focus.
   */
  public Paint picked() {
    if (this.wave.isBoss() && this.precise()) {
      return this.selected;
    }
    if (Session.previewAllColours || this.isMouseDown(MouseCode.RIGHT)) {
      return null;
    }
    return this.selected;
  }

  /** The colour picked with 1 to 3, E and Q, whatever the mouse buttons do. */
  Paint selectedColour() {
    return this.selected;
  }

  /** Picks a colour, with a click. */
  private void pick(Paint colour) {
    if (colour != this.selected) {
      if (this.effects.changeColour(this.selected, colour, this.time)) {
        this.burst(this.painter.getX(), this.painter.getY(), Look.GOLD, 8, 110);
      }
      this.selected = colour;
      if (this.wave.isBoss()) {
        this.guide.select(colour);
      }
      Sfx.play(this, "click", 45);
    }
  }

  public Enemy boss() {
    return this.boss;
  }

  /** Paint drops picked up during this wave (with the income bonus), whole drops only. */
  public int collected() {
    return (int) this.collected;
  }

  @Override
  public void run() {
    if (this.over) {
      this.updateHurtShader(1.0 / 60); // a last hit fades out
      if (this.varnish != null) {
        if (this.varnish.step()) {
          this.varnish = null;
          this.unveiled(this.endingFell);
        }
        return;
      }
      if (this.gathering) {
        this.gather();
      } else {
        this.playOutro();
      }
      return;
    }
    double dt = 1.0 / 60;
    this.time += dt;
    this.ticks++;
    this.updateHurtShader(dt);
    Paint focus = this.precise() ? this.selected : null;
    if (this.effects.tick(this.grid, dt, this.painter.getX(), this.painter.getY(),
        !this.painter.isStandingStill(), focus)) {
      this.burst(this.painter.getX(), this.painter.getY(), Look.CALM, 12, 160);
    }
    if (this.wave.isBoss()) {
      this.finished = this.grid.finishedRegions();
      for (int region : this.finished) {
        if (this.cheered.add(region)) {
          this.regionFinished(region);
        }
      }
    }
    if (this.grid.focus() != null && this.time >= this.nextSweat) {
      this.nextSweat = this.time + 0.22;
      this.sweatSide = -this.sweatSide;
      this.add(new Sweat(this, this.painter.getX() + 24 * this.sweatSide, this.painter.getY() + 14, this.sweatSide));
    }
    if (this.run.health() <= 0) {
      this.painterFell();
      return;
    }
    if (this.copyCheck != null) {
      this.copyCheck.update();
      this.guide.update();
    }
    this.spawnEnemies(dt);
    this.paint.flush();
    if (this.outlines != null) {
      this.outlines.update();
    }
    this.hud.update();
    this.updateCamera();
    if (this.time >= this.wave.duration()) {
      this.endWave();
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.TAB && !this.over && this.wave.isBoss()) {
      this.pauseWith(new CopyInspection(this.wave, this.grid, this.outlines));
      return;
    }
    if (key == KeyCode.ESCAPE && !this.over) {
      this.pauseWith(new painter.game.screens.PauseMenu());
      return;
    }
    if (!this.over && key == KeyCode.B) {
      this.paint.setStainless(true);
      boolean blotted = this.effects.blot(this.grid, this.painter.getMouseX(), this.painter.getMouseY(), this.time);
      this.paint.setStainless(false);
      if (blotted) {
        this.burst(this.painter.getMouseX(), this.painter.getMouseY(), Look.CANVAS, 8, 110);
      }
    }
    Paint direct = switch (key) {
      case DIGIT_1, NUMPAD_1 -> Paint.RED;
      case DIGIT_2, NUMPAD_2 -> Paint.BLUE;
      case DIGIT_3, NUMPAD_3 -> Paint.YELLOW;
      case DIGIT_4, NUMPAD_4 -> Paint.WHITE;
      default -> null;
    };
    if (!this.over && direct != null && (direct == Paint.WHITE || this.run.waveColours().contains(direct))) {
      this.pick(direct);
    }
    if (!this.over && (key == KeyCode.E || key == KeyCode.Q)) {
      // E: the next colour carried, Q: the one before
      this.pick(this.run.turnPick(this.selected, key == KeyCode.E ? 1 : -1));
    }
    if (Session.debug && key == KeyCode.F2) {
      this.time = this.wave.duration();
    }
    if (Session.debug && key == KeyCode.F4) {
      // drops all over the floor, to see them fly home at the end of the wave,
      for (int i = 0; i < 25; i++) {
        this.add(new Drop(this, (this.rnd.nextDouble() * 2 - 1) * (HW - 30), (this.rnd.nextDouble() * 2 - 1) * (HH - 30)));
      }
      // and a deep breath to the painter's right
      this.add(new Breath(this, this.painter.getX() + 90, this.painter.getY()));
    }
    if (Session.debug && key == KeyCode.F5 && this.boss != null && !this.boss.isDead()) {
      this.boss.damage(1e9);
    }
    if (Session.debug && key == KeyCode.F3) {
      if (this.wave.isBoss()) {
        // the copy, painted right, cell by cell
        Template copy = this.wave.template();
        for (int row = 0; row < this.grid.rows(); row++) {
          for (int col = 0; col < this.grid.cols(); col++) {
            Paint want = copy.wantAt(this.grid, col, row).paint;
            if (want != null) {
              this.grid.paint(this.grid.centerX(col), this.grid.centerY(row), 0.1, want, 1);
            }
          }
        }
      } else {
        this.grid.paint(0, 0, 600, this.run.mainColor(), 1);
      }
    }
  }

  private void spawnEnemies(double dt) {
    if (!this.wave.keepsSpawning(this.boss != null && this.boss.isDead())) {
      return;
    }
    for (int i = 0; i < this.spawnClock.length; i++) {
      WaveSpec.Spawn s = this.wave.spawns().get(i);
      if (this.time < s.from()) {
        continue;
      }
      this.spawnClock[i] -= dt;
      if (this.spawnClock[i] > 0) {
        continue;
      }
      this.spawnClock[i] = s.every();
      long alive = this.enemies.stream().filter(e -> e.type() == s.type()).count()
          + this.find(SpawnMarker.class).size() / Math.max(1, this.spawnClock.length);
      if (alive >= s.max()) {
        continue;
      }
      double x, y;
      int tries = 0;
      do {
        x = (this.rnd.nextDouble() * 2 - 1) * (HW - 40);
        y = (this.rnd.nextDouble() * 2 - 1) * (HH - 40);
      } while (Math.hypot(x - this.painter.getX(), y - this.painter.getY()) < 200 && ++tries < 20);
      this.add(new SpawnMarker(this, s.type(), x, y, this.wave.healthScale()));
    }
  }

  /** The painted share just reached the goal: a cheer. */
  /** The goal is met: the HUD's meter turns gold (Hud); here the arena cheers. */
  void goalReached() {
    this.shake(4);
    this.burst(this.painter.getX(), this.painter.getY(), Look.GOLD, 14, 260);
  }

  /** Shakes the view for a moment, by up to {@code amount} stage pixels. */
  /** The painter was hit: the arena darkens from the edges, more for a harder hit. */
  void flashHurt(double amount) {
    this.hurtFlash = Math.max(this.hurtFlash, Math.min(1, amount));
  }

  /** The hurt shader fades; with little health left a weak darkness keeps pulsing like a heartbeat. */
  private void updateHurtShader(double dt) {
    this.hurtFlash = Math.max(0, this.hurtFlash - dt * 1.8);
    double share = 1 - this.run.stressShare();
    double pulse = this.over || share > 0.3 ? 0 : (0.3 - share) / 0.3 * (0.25 + 0.15 * Math.pow(Math.abs(Math.sin(this.time * 2.6)), 6));
    double strength = Math.max(this.hurtFlash, pulse);
    if (strength <= 0.01) {
      if (this.getShaders().isActive("hurt")) {
        this.getShaders().deactivate("hurt");
      }
      return;
    }
    if (!this.getShaders().isActive("hurt")) {
      this.getShaders().activate("hurt");
    }
    this.hurtShader.set("strength", strength);
  }

  void shake(double amount) {
    this.shake = Math.max(this.shake, amount);
  }

  /** Where the camera wants to look along x: at the painter, but not further past the floor than the margin. */
  private double followX() {
    double reach = Math.max(0, HW + MARGIN_SIDE - Main.WIDTH / 2.0);
    return Math.max(-reach, Math.min(reach, this.painter.getX()));
  }

  private double followY() {
    double top = HH + MARGIN_TOP - Main.HEIGHT / 2.0, bottom = -(HH + MARGIN_BOTTOM - Main.HEIGHT / 2.0);
    return Math.max(Math.min(bottom, top), Math.min(top, this.painter.getY()));
  }

  /** The camera eases after the painter, as in Brotato, and shakes on top of that. */
  private void updateCamera() {
    this.lookX += (this.followX() - this.lookX) * 0.12;
    this.lookY += (this.followY() - this.lookY) * 0.12;
    double sx = 0, sy = 0;
    if (this.shake < 0.2) {
      this.shake = 0;
    } else {
      sx = (this.rnd.nextDouble() * 2 - 1) * this.shake;
      sy = (this.rnd.nextDouble() * 2 - 1) * this.shake;
      this.shake *= 0.85;
    }
    this.getCamera().setPosition(this.lookX + sx, this.lookY + sy);
  }

  /** A burst of paint droplets flying apart. */
  void burst(double x, double y, org.openpatch.scratch.Color color, int count, double speed) {
    for (int i = 0; i < count; i++) {
      // Keep the seeded random sequence identical when focus hides decorative droplets.
      Droplet drop = new Droplet(this, x, y, color, speed * (0.5 + this.rnd.nextDouble()));
      if (!this.wave.isBoss() || !this.precise() || i % 4 == 0) {
        this.add(drop);
      }
    }
  }

  /** The painter was hit: no "not a scratch" for this wave. */
  void noteHurt() {
    this.hurt = true;
  }

  void spawn(Enemy enemy) {
    Session.profile.see("enemy:" + enemy.type().id());
    this.enemies.add(enemy);
    this.add(enemy);
    enemy.placeBody();
    if (enemy.type().role == EnemyType.Role.BOSS) {
      this.boss = enemy;
      Sfx.play(this, "boss", 90);
    }
  }

  void enemyDied(Enemy enemy) {
    this.enemies.remove(enemy);
    Sfx.play(this, "poof", 55);
    enemy.dropLoot();
    if (this.rnd.nextDouble() < this.run.stats().extraDropChance()) {
      this.add(new Drop(this, enemy.getX(), enemy.getY())); // a lucky extra
    }
    if (this.run.stress() > 0 && this.rnd.nextDouble() < this.run.breathChance()) {
      this.add(new Breath(this, enemy.getX(), enemy.getY())); // a moment to calm down
    }
    enemy.fall();
    if (enemy.type().role == EnemyType.Role.BOSS) {
      // no splash over the copy: the escort flees, and the rest of the wave is for painting
      this.burst(enemy.getX(), enemy.getY(), Look.GOLD, 24, 260);
      this.shake(14);
      enemy.remove();
      this.routEscort();
      return;
    }
    if (!enemy.breakUp()) {
      this.shake(3);
      enemy.remove();
      return;
    }
    this.creditKill(enemy);
    // a fallen cleaner turns into the painter's paint
    this.grid.paint(enemy.getX(), enemy.getY() - 10, 16 + 4 * enemy.type().drops, this.run.mainColor(),
        this.run.stats().dryTime);
    this.burst(enemy.getX(), enemy.getY(), Look.of(this.run.mainColor()), 10, 160);
    this.shake(3);
    enemy.remove();
  }

  /** The boss fell: every other enemy runs off the floor, and those about to appear do not. */
  private void routEscort() {
    for (Enemy e : List.copyOf(this.enemies)) {
      this.enemies.remove(e);
      e.flee();
    }
    for (SpawnMarker m : this.find(SpawnMarker.class)) {
      this.burst(m.getX(), m.getY(), Look.WHITE, 5, 90);
      m.remove();
    }
  }

  /** The painter took a deep breath: stress goes, and a soft mint puff shows it. */
  void breathe(double x, double y) {
    this.run.breathe();
    Sfx.play(this, "pickup", 45);
    this.burst(x, y, Look.CALM, 12, 120);
    this.hurtFlash = 0;
  }

  /** Frames since the wave began. */
  int ticks() {
    return this.ticks;
  }

  /** Cleaners taken out this wave with {@code colour}: for a colour hunt. */
  public int kills(Paint colour) {
    int i = java.util.List.of(Paint.PRIMARIES).indexOf(colour);
    return i < 0 ? 0 : this.kills[i];
  }

  /**
   * A cleaner fell: it counts for every primary loaded now or in the paint it fell on (the colour
   * a shot paints where it hits), each once.
   */
  private void creditKill(Enemy enemy) {
    Paint under = this.grid.paintAt(this.grid.col(enemy.getX()), this.grid.row(enemy.getY() - 8));
    for (int i = 0; i < 3; i++) {
      Paint p = Paint.PRIMARIES[i];
      if (this.selected == p || (under != null && this.grid.contains(under, p))) {
        this.kills[i]++;
      }
    }
  }

  /** The commission was just met: a cheer. */
  void commissionMet() {
    Sfx.play(this, "pickup", 60);
    this.burst(this.painter.getX(), this.painter.getY(), Look.GOLD, 12, 220);
    this.shake(3);
  }

  void collect() {
    Sfx.play(this, "pickup", 30);
    this.collected += this.run.stats().income;
  }

  /** The nearest living enemy whose body is within {@code extra} of the point, or null. */
  Enemy enemyAt(double x, double y, double extra) {
    Enemy best = null;
    double bestD = Double.MAX_VALUE;
    for (Enemy e : this.enemies) {
      double d = Math.hypot(e.getX() - x, e.getY() - y);
      if (d < e.radius() + extra && d < bestD) {
        best = e;
        bestD = d;
      }
    }
    return best;
  }

  /** Damages every enemy whose body the circle touches. */
  void hitEnemies(double x, double y, double radius, double damage) {
    for (Enemy e : List.copyOf(this.enemies)) {
      if (Math.hypot(e.getX() - x, e.getY() - y) < e.radius() + radius) {
        e.damage(damage);
      }
    }
  }

  /**
   * Somewhere with the painter's paint near (x, y), for a cleaner to walk to: the nearest of some
   * cells picked at random, wet ones if {@code wetOnly}; the painter's position when there is none.
   */
  double[] findPaint(double x, double y, boolean wetOnly) {
    double bestD = Double.MAX_VALUE, bx = this.painter.getX(), by = this.painter.getY();
    for (int i = 0; i < 60; i++) {
      int col = this.rnd.nextInt(this.grid.cols()), row = this.rnd.nextInt(this.grid.rows());
      byte v = this.grid.get(col, row);
      if (v < 1 || v > 7 || (wetOnly && !this.grid.isWet(col, row))) {
        continue;
      }
      double cx = this.grid.centerX(col), cy = this.grid.centerY(row);
      double d = Math.hypot(cx - x, cy - y);
      if (d < bestD) {
        bestD = d;
        bx = cx;
        by = cy;
      }
    }
    return new double[] {bx, by};
  }

  /** The painter's paint laid down last near (x, y), wet: where a feather duster goes. */
  double[] findFreshPaint(double x, double y) {
    double best = Double.MAX_VALUE, bx = this.painter.getX(), by = this.painter.getY();
    for (int i = 0; i < 80; i++) {
      int col = this.rnd.nextInt(this.grid.cols()), row = this.rnd.nextInt(this.grid.rows());
      byte v = this.grid.get(col, row);
      if (v < 1 || v > 7 || !this.grid.isWet(col, row)) {
        continue;
      }
      double cx = this.grid.centerX(col), cy = this.grid.centerY(row);
      // the youngest wins; distance only breaks near ties
      double score = this.grid.age(col, row) + Math.hypot(cx - x, cy - y) / 400;
      if (score < best) {
        best = score;
        bx = cx;
        by = cy;
      }
    }
    return new double[] {bx, by};
  }

  void painterFell() {
    if (this.over) {
      return;
    }
    this.finish(true);
  }

  private void endWave() {
    this.finish(false);
  }

  /** The wave is over: the drops left on the floor fly to the painter, then the wave ends (endWave). */
  private void finish(boolean fell) {
    this.over = true;
    this.endingFell = fell;
    List<Drop> drops = new ArrayList<>(this.find(Drop.class));
    PainterSprite p = this.painter;
    drops.sort(java.util.Comparator.comparingDouble(d -> Math.hypot(d.getX() - p.getX(), d.getY() - p.getY())));
    for (int i = 0; i < drops.size(); i++) {
      // nearest first, one after another, so they arrive as a stream
      drops.get(i).callHome(Math.min(0.8, i * 0.035));
    }
    this.gathering = !drops.isEmpty();
    this.gatherTime = 0;
    if (!this.gathering) {
      this.endWave(fell);
    }
  }

  /** The drops fly home; the counter in the HUD climbs. At most a few seconds, then the wave ends. */
  private void gather() {
    this.gatherTime += 1.0 / 60;
    this.hud.update();
    if (this.find(Drop.class).isEmpty() || this.gatherTime > 2.5) {
      for (Drop d : this.find(Drop.class)) {
        this.collect();
        d.remove();
      }
      this.gathering = false;
      this.endWave(this.endingFell);
    }
  }

  private void endWave(boolean fell) {
    // the painting shows the floor, not the hurt
    this.hurtFlash = 0;
    this.getShaders().deactivate("hurt");
    if (this.copyCheck != null) {
      this.copyCheck.erase(); // not part of the painting
    }
    this.grid.dryAll();
    this.paint.flush();
    // the floor is redrawn as a finished painting before its picture is taken (unveiled)
    this.endingFell = fell;
    this.varnish = new Varnish(this, this.grid, this.shapes, this.outlines);
    Sfx.play(this, "stripe", 45);
  }

  /** Whether the end of the wave is still unveiling its painting. */
  public boolean isUnveiling() {
    return this.varnish != null;
  }

  /** The painting is finished: the result, its picture for the gallery, then the outro. */
  private void unveiled(boolean fell) {
    double score = this.wave.score(this.grid);
    painter.core.Commission job = this.run.commission();
    int paid = job != null && job.met(this.grid, this::kills) ? job.reward() : 0;
    WaveResult result = new WaveResult(fell ? Math.min(score, this.wave.target() - 0.001) : score,
        this.wave.target(), this.collected(), paid);
    Sfx.play(this, result.passed() && !fell ? "wave_won" : "wave_lost", 70);
    Session.profile.afterWave(this.run, result, this.hurt || fell);
    // the picture is taken now, while everything stands still anyway, and written during the outro
    this.painting = this.takePainting(score, result.frame());
    // the camera eases out to the whole floor (playOutro), then the painting goes to the gallery
    this.ending = result;
    this.endingFell = fell;
    this.endingScore = score;
    this.outro = 0;
    this.outroX = this.getCamera().getX();
    this.outroY = this.getCamera().getY();
  }

  /**
   * The end of a wave: the floor shrinks to where its painting will hang, the painter, the cleaners
   * and the HUD fade, then the wall of the gallery crossfades in around it.
   */
  private void playOutro() {
    if (this.ending == null) {
      return;
    }
    this.outro += 1.0 / 60;
    double t = Math.min(1, this.outro / OUTRO), e = t * t * (3 - 2 * t);
    // the zoom shrinks at an even pace; the floor's centre glides from where it is on the screen
    double zoom = 100 * Math.pow(WaveEndStage.PAINTING_W / W, e);
    double cx = -this.outroX * (1 - e) + WaveEndStage.PAINTING_X * e;
    double cy = -this.outroY * (1 - e) + WaveEndStage.PAINTING_Y * e;
    this.getCamera().setZoom(zoom);
    this.getCamera().setPosition(-cx * 100 / zoom, -cy * 100 / zoom);
    double fade = Math.min(1, t * 1.6);
    for (Sprite s : this.getAll()) {
      s.setTransparency(Math.max(s.getTransparency(), 100 * fade));
    }
    this.hud.fade(fade);
    if (this.outro >= OUTRO + 0.1) {
      WaveResult result = this.ending;
      this.ending = null;
      Gallery.Painting painting = this.hangPainting();
      WaveEndStage next = new WaveEndStage(this.run, this.wave, result, painting, this.endingFell);
      Window.getInstance().transitionToStage(() -> next, org.openpatch.scratch.Transition.CROSSFADE, 0.5);
    }
  }

  /** Takes the floor as a picture, without the sprites and the guide, and starts writing it to a file. */
  private Gallery.Painting takePainting(double score, FrameTier frame) {
    // only for the picture, taken within this tick: the screen never shows the floor bare
    List<Sprite> hidden = new ArrayList<>();
    for (Sprite s : this.getAll()) {
      if (s.getLayer() != Layer.UI && s.isVisible()) {
        s.hide();
        hidden.add(s);
      }
    }
    this.guide.erase();
    // the whole floor fills the window for the picture, for this tick only
    double zoom = this.getCamera().getZoom(), cx = this.getCamera().getX(), cy = this.getCamera().getY();
    this.getCamera().setZoom(100 * Main.WIDTH / W);
    this.getCamera().setPosition(0, 0);
    Pixels pixels = Pixels.of(this);
    this.getCamera().setZoom(zoom);
    this.getCamera().setPosition(cx, cy);
    hidden.forEach(Sprite::show);
    if (this.wave.isBoss()) {
      this.guide.draw(this.wave.template(), -HW, HH, W, H, 0.72, this.selected);
    }
    Gallery.Painting p = new Gallery.Painting();
    p.run = Session.runNumber;
    p.wave = this.wave.number();
    p.score = score;
    p.target = this.wave.target();
    p.frame = frame.id();
    p.master = this.wave.isBoss() ? this.wave.template().name() : "";
    p.title = this.wave.isBoss() ? Lang.t("title.study", this.wave.template().name())
        : Titles.title(Session.gallery.made() + 1, this.grid.dominant(), this.rnd);
    p.time = System.currentTimeMillis();
    Path file = Session.gallery.folder().resolve("run" + p.run + "-wave" + p.wave + "-" + p.time + ".png");
    // writing the PNG takes a fifth of a second: not on the game thread, the outro would stutter
    this.saving = new Thread(() -> {
      try {
        pixels.save(file.toString());
        p.file = file.toAbsolutePath().toString();
      } catch (IOException e) {
        System.err.println("The painting could not be saved: " + e.getMessage());
      }
    }, "painting");
    this.saving.start();
    return p;
  }

  /** Waits for the painting's file (written by the time the outro ends) and puts it in the gallery. */
  private Gallery.Painting hangPainting() {
    try {
      this.saving.join();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    if (this.painting.file != null) {
      Session.gallery.add(this.painting);
    }
    return this.painting;
  }
}
