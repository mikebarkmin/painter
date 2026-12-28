package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;
import painter.game.Art;

/**
 * How a character looks: its picture, animated by code rather than by frames. It follows its
 * owner (a sprite without a costume that holds the position and the rules), hops and squashes
 * when walking, breathes when standing, leans and waddles toward where it goes and casts a soft
 * shadow. It pops in when it appears, squishes and flashes white when hit and pops flat when it
 * falls. A tense body (the painter focusing) braces: it crouches, hops and waddles less, holds
 * its breath, leans in and trembles a little.
 */
final class Body extends Sprite {

  private static final double DT = 1.0 / 60;

  private final ArenaStage arena;
  private final Sprite owner;
  private final Sprite shadow = new Sprite();
  private final double baseW, baseH;
  /** Hops per second while walking, and how high (stage pixels). */
  private final double stepRate, hopHeight;
  private double age, phase, moving, lean, squish, flash, lastX, lastY, tension;
  private boolean tense;
  private double dying = -1;
  private boolean placed;

  /**
   * @param picture the costume's path
   * @param percent the size the picture is drawn at
   */
  Body(ArenaStage arena, Sprite owner, String picture, double percent, double stepRate, double hopHeight) {
    this.arena = arena;
    this.owner = owner;
    this.stepRate = stepRate;
    this.hopHeight = hopHeight;
    this.addCostume("look", picture);
    this.setSize(percent);
    this.baseW = this.getWidth();
    this.baseH = this.getHeight();
    // stands on its feet: squashing keeps them on the floor
    this.setRotationCenter(this.baseW * 100 / percent / 2, this.baseH * 100 / percent * 0.94);
    this.setRotationStyle(RotationStyle.ALL_AROUND_UPRIGHT);
    this.disableHitbox();
    this.shadow.addCostume("shadow", Art.ui("shadow"));
    this.shadow.setLayer(Layer.BACKGROUND);
    // figures stand on the foreground layer, above the marks CopyCheck draws on its canvas
    this.setLayer(Layer.FOREGROUND);
    this.shadow.disableHitbox();
  }

  /**
   * Puts the body and its shadow on the stage, where the owner stands. Hidden until its first run
   * (which sets size and pose): a sprite added during a tick is drawn once before it runs.
   */
  void place() {
    this.setPosition(this.owner.getX(), this.owner.getY());
    this.shadow.setPosition(this.owner.getX(), this.owner.getY());
    this.hide();
    this.shadow.hide();
    this.arena.add(this.shadow);
    this.arena.add(this);
  }

  /** A squish and a white flash, for a hit. */
  void hit(double strength) {
    this.squish = Math.min(1, this.squish + strength);
    this.flash = 0.07;
  }

  /** Braces while true, eases back when false. */
  void setTense(boolean tense) {
    this.tense = tense;
  }

  /** Pops flat and goes away. */
  void die() {
    if (this.dying < 0) {
      this.dying = 0;
    }
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    double x = this.owner.getX(), y = this.owner.getY();
    if (!this.placed) {
      this.lastX = x;
      this.lastY = y;
      this.placed = true;
      this.show();
      this.shadow.show();
    }
    double vx = (x - this.lastX) / DT, vy = (y - this.lastY) / DT;
    this.lastX = x;
    this.lastY = y;
    this.age += DT;

    double scale = this.owner.getSize() / 100;
    double sx = 1, sy = 1, hop = 0;
    if (this.dying >= 0) {
      // flattens into a puddle and fades
      this.dying += DT;
      double k = Math.min(1, this.dying / 0.22);
      sx = 1 + 0.7 * k;
      sy = 1 - 0.85 * k;
      this.setTransparency(100 * k);
      this.shadow.setTransparency(100);
      if (k >= 1) {
        this.shadow.remove();
        this.remove();
        return;
      }
    } else {
      double speed = Math.hypot(vx, vy);
      this.moving += ((speed > 8 ? 1 : 0) - this.moving) * Math.min(1, 10 * DT);
      this.tension += ((this.tense ? 1 : 0) - this.tension) * Math.min(1, 8 * DT);
      // tense steps are slower, flatter shuffles
      this.phase += DT * this.stepRate * Math.PI * this.moving * (1 - 0.35 * this.tension);
      hop = Math.abs(Math.sin(this.phase)) * this.hopHeight * this.moving * (1 - 0.75 * this.tension);
      // squashed on landing, stretched in the air; breathing when standing, a held breath when tense
      double bounce = -0.08 * Math.cos(2 * this.phase) * this.moving * (1 - 0.6 * this.tension);
      double breathe = 0.03 * Math.sin(this.age * (2.6 - 1.2 * this.tension)) * (1 - this.moving) * (1 - 0.7 * this.tension);
      double tremble = 0.012 * Math.sin(this.age * 47) * this.tension;
      sy = 1 + bounce + breathe - 0.07 * this.tension;
      sx = 1 - 0.8 * (bounce + breathe) + 0.05 * this.tension + tremble;
      this.squish *= Math.exp(-10 * DT);
      sx *= 1 + 0.3 * this.squish;
      sy *= 1 - 0.3 * this.squish;
      // pops in when it appears: grows past its size and settles
      if (this.age < 0.35) {
        double t = this.age / 0.35 - 1, c = 2.2;
        double pop = 1 + (c + 1) * t * t * t + c * t * t;
        sx *= pop;
        sy *= pop;
      }
      double wantLean = Math.max(-1, Math.min(1, vx / 200)) * 8 * this.moving;
      this.lean += (wantLean - this.lean) * Math.min(1, 12 * DT);
      this.setTransparency(this.owner.getTransparency());
    }
    double waddle = Math.sin(this.phase) * 5 * this.moving * (1 - 0.8 * this.tension);
    boolean left = this.owner.getDirection() > 180;
    // leans in toward where it faces while tense
    double tilt = (left ? -this.lean : this.lean) + waddle + 6 * this.tension;
    this.setDirection(left ? 270 - tilt : 90 + tilt);

    this.setWidth(Math.max(0.1, this.baseW * scale * sx));
    this.setHeight(Math.max(0.1, this.baseH * scale * sy));
    double feet = y - this.baseH * scale * 0.44;
    this.setPosition(x, feet + hop);

    if (this.flash > 0) {
      this.flash -= DT;
      this.setBrightnessEffect(this.flash > 0 ? 100 : 0); // a white silhouette
    }

    double sw = this.baseW * scale * 0.9 * (1 - hop / 60);
    this.shadow.setWidth(sw);
    this.shadow.setHeight(sw * 0.36);
    this.shadow.setPosition(x, feet + 2);
    if (this.dying < 0) {
      this.shadow.setTransparency(25 + hop * 2);
    }
  }
}
