package painter.game.arena;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Pixels;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.core.EnemyType;
import painter.core.FrameTier;
import painter.core.PaintGrid;
import painter.core.Run;
import painter.core.Titles;
import painter.core.Tool;
import painter.core.WaveResult;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Gallery;
import painter.game.Look;
import painter.game.Session;
import painter.game.Sfx;
import painter.game.screens.WaveEndStage;

/**
 * One wave. The floor is a {@link PaintGrid} shown by a {@link PaintLayer}; when the time is up the
 * floor dries, is judged against the wave's target and hung in the gallery as a painting.
 */
public final class ArenaStage extends Stage {

  public static final double CELL = 6;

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
  private double time;
  private double collected;
  private boolean over;
  private double shake;
  private painter.game.ui.Label popup;
  private double popupAge;

  public ArenaStage(Run run) {
    this.run = run;
    this.wave = run.currentWave();
    this.rnd = new Random(run.seed() * 31 + this.wave.number());
    Sfx.load(this);
    Sfx.arenaMusic();
    Sfx.play(this, "wave_start", 60);
    this.addBackdrop("floor", Art.floor(Art.FLOORS[(this.wave.number() - 1) / 5 % Art.FLOORS.length]), true);
    this.paint = new PaintLayer(this, this.grid);
    this.guide = new GuideLayer(this, Layer.BACKGROUND);
    if (this.wave.isBoss()) {
      this.guide.draw(this.wave.template(), -480, 270, 960, 540, 0.72);
    }
    this.painter = new PainterSprite(this);
    this.add(this.painter);
    this.painter.placeBody();
    List<Tool> tools = run.tools();
    for (int i = 0; i < tools.size(); i++) {
      this.add(new ToolMount(this, tools.get(i), i, tools.size()));
    }
    this.spawnClock = new double[this.wave.spawns().size()];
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

  public boolean isOver() {
    return this.over;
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
      return;
    }
    double dt = 1.0 / 60;
    this.time += dt;
    this.grid.tick(dt);
    this.spawnEnemies(dt);
    this.paint.flush();
    this.hud.update();
    this.updateShake();
    this.updatePopup();
    if (this.time >= this.wave.duration()) {
      this.endWave();
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE && !this.over) {
      this.pauseWith(new painter.game.screens.PauseMenu());
      return;
    }
    if (Session.debug && key == KeyCode.F2) {
      this.time = this.wave.duration();
    }
    if (Session.debug && key == KeyCode.F3) {
      this.grid.paint(0, 0, 600, this.run.mainColor(), 1);
    }
  }

  private void spawnEnemies(double dt) {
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
        x = this.rnd.nextDouble() * 880 - 440;
        y = this.rnd.nextDouble() * 390 - 240;
      } while (Math.hypot(x - this.painter.getX(), y - this.painter.getY()) < 200 && ++tries < 20);
      this.add(new SpawnMarker(this, s.type(), x, y, this.wave.healthScale()));
    }
  }

  /** The painted share just reached the goal: a cheer. */
  void goalReached() {
    this.shake(4);
    this.burst(this.painter.getX(), this.painter.getY(), Look.GOLD, 14, 260);
    if (this.popup == null) {
      this.popup = new painter.game.ui.Label("Goal reached!", 0, 60, 44, Look.GOLD).heading();
      this.add(this.popup);
    }
    this.popup.show();
    this.popupAge = 0;
  }

  private void updatePopup() {
    if (this.popup == null || !this.popup.isVisible()) {
      return;
    }
    this.popupAge += 1.0 / 60;
    // jumps in big, settles, floats up and goes
    double a = this.popupAge;
    this.popup.setTextSize(44 * (a < 0.15 ? 0.6 + a / 0.15 * 0.6 : Math.max(1, 1.2 - (a - 0.15) * 2)));
    this.popup.setY(60 + Math.max(0, a - 1) * 60);
    if (a > 1.8) {
      this.popup.hide();
    }
  }

  /** Shakes the view for a moment, by up to {@code amount} stage pixels. */
  void shake(double amount) {
    this.shake = Math.max(this.shake, amount);
  }

  private void updateShake() {
    if (this.shake < 0.2) {
      this.shake = 0;
      this.getCamera().setPosition(0, 0);
      return;
    }
    this.getCamera().setPosition((this.rnd.nextDouble() * 2 - 1) * this.shake,
        (this.rnd.nextDouble() * 2 - 1) * this.shake);
    this.shake *= 0.85;
  }

  /** A burst of paint droplets flying apart. */
  void burst(double x, double y, org.openpatch.scratch.Color color, int count, double speed) {
    for (int i = 0; i < count; i++) {
      this.add(new Droplet(this, x, y, color, speed * (0.5 + this.rnd.nextDouble())));
    }
  }

  void spawn(Enemy enemy) {
    this.enemies.add(enemy);
    this.add(enemy);
    enemy.placeBody();
    if (enemy.type() == EnemyType.GRID_MASTER) {
      this.boss = enemy;
      Sfx.play(this, "boss", 90);
    }
  }

  void enemyDied(Enemy enemy) {
    this.enemies.remove(enemy);
    Sfx.play(this, "poof", 55);
    enemy.dropLoot();
    enemy.fall();
    // a fallen cleaner turns into the painter's paint
    double r = enemy.type() == EnemyType.GRID_MASTER ? 90 : 16 + 4 * enemy.type().drops;
    this.grid.paint(enemy.getX(), enemy.getY() - 10, r, this.run.mainColor(), this.run.stats().dryTime);
    this.burst(enemy.getX(), enemy.getY(), Look.of(this.run.mainColor()), 10, 160);
    this.shake(enemy.type() == EnemyType.GRID_MASTER ? 14 : 3);
    enemy.remove();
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

  void painterFell() {
    if (this.over) {
      return;
    }
    this.finish(true);
  }

  private void endWave() {
    this.finish(false);
  }

  private void finish(boolean fell) {
    this.over = true;
    this.getCamera().setPosition(0, 0);
    for (Drop d : this.find(Drop.class)) {
      this.collect();
      d.remove();
    }
    this.grid.dryAll();
    this.paint.flush();
    double score = this.wave.score(this.grid);
    boolean met = this.wave.commission() != null && this.wave.commission().met(this.grid);
    WaveResult result = new WaveResult(fell ? Math.min(score, this.wave.target() - 0.001) : score,
        this.wave.target(), met, met ? this.wave.commission().reward() : 0, this.collected());
    Gallery.Painting painting = this.hangPainting(score, result.frame());
    Sfx.play(this, result.passed() && !fell ? "wave_won" : "wave_lost", 70);
    Window.getInstance().transitionToStage(new WaveEndStage(this.run, this.wave, result, painting, fell), 0.6);
  }

  /** Saves the floor as a picture, without the sprites and the guide, and puts it in the gallery. */
  private Gallery.Painting hangPainting(double score, FrameTier frame) {
    for (Sprite s : this.getAll()) {
      if (s.getLayer() != Layer.UI) {
        s.hide();
      }
    }
    this.guide.erase();
    Pixels pixels = Pixels.of(this);
    Gallery.Painting p = new Gallery.Painting();
    p.run = Session.runNumber;
    p.wave = this.wave.number();
    p.score = score;
    p.target = this.wave.target();
    p.frame = frame.id();
    p.master = this.wave.isBoss() ? this.wave.template().name() : "";
    p.title = this.wave.isBoss() ? "Study after \"" + this.wave.template().name() + "\""
        : Titles.title(Session.gallery.count() + 1, this.grid.dominant(), this.rnd);
    p.time = System.currentTimeMillis();
    Path file = Session.gallery.folder().resolve("run" + p.run + "-wave" + p.wave + "-" + p.time + ".png");
    try {
      pixels.save(file.toString());
      p.file = file.toAbsolutePath().toString();
      Session.gallery.add(p);
    } catch (IOException e) {
      System.err.println("The painting could not be saved: " + e.getMessage());
    }
    return p;
  }
}
