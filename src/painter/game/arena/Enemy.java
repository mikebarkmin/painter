package painter.game.arena;

import org.openpatch.scratch.Sprite;
import painter.core.BossAttack;
import painter.core.EnemyType;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.game.Art;

/**
 * A cleaner, a rival painter or a boss. Cleaners walk to the painter's paint and wipe it, rival
 * painters spread their own colour, and everyone hurts the painter on contact. The floor fights
 * back: green paint slows them, purple stings, orange bursts when it is wiped.
 */
public class Enemy extends Sprite {

  private final ArenaStage arena;
  private final EnemyType type;
  private final double maxHealth;
  private double health;
  private double tx, ty, retarget, heading;
  private double grow = 1;
  /** A boss's next attack comes when this runs out. */
  private double attackClock = 3;
  /** Announced stripes: across (at y) and/or down (at x), and when they land. */
  private double stripeX, stripeY, stripeWait = -1;
  private boolean stripeAcross, stripeDown;
  /** Announced dots, and when they land. */
  private final java.util.List<double[]> dots = new java.util.ArrayList<>();
  private double dotsWait = -1;
  /** The Smudger's dash: how far it goes, and how much of it is left. */
  private double dashLength, dashLeft;
  private BossAttack sequence;
  private int nextMark;
  private double sequenceTime;
  /** Successive attacks can change direction or pattern. */
  private int attacks;
  private final double healthScale;
  static final double DOT_RADIUS = 30, DASH_REACH = 40;
  /** A squeegee stops and wiggles before each run. */
  private double windup;
  private boolean dead, fleeing;
  private final Body body;

  public Enemy(ArenaStage arena, EnemyType type, double x, double y, double healthScale) {
    this.arena = arena;
    this.type = type;
    this.healthScale = healthScale;
    this.maxHealth = type.health * healthScale;
    this.health = this.maxHealth;
    this.disableHitbox();
    this.setPosition(x, y);
    this.body = switch (type) {
      case MOP -> new Body(arena, this, Art.enemy(type.id()), 100, 2.4, 3);
      case SQUEEGEE -> new Body(arena, this, Art.enemy(type.id()), 100, 4.2, 2);
      case SPONGE -> new Body(arena, this, Art.enemy(type.id()), 100, 2.0, 7);
      case FEATHER_DUSTER -> new Body(arena, this, Art.enemy(type.id()), 100, 5.0, 6);
      case SPRAY_BOTTLE -> new Body(arena, this, Art.enemy(type.id()), 100, 2.2, 3);
      case SOAP_BUBBLE -> new Body(arena, this, Art.enemy(type.id()), 100, 1.2, 1);
      case VACUUM -> new Body(arena, this, Art.enemy(type.id()), 100, 1.8, 2);
      case GRAFFITI_KID -> new Body(arena, this, Art.enemy(type.id()), 100, 3.6, 5);
      case GRID_MASTER, DOT_QUEEN, SMUDGER, CRITIC, STAMP_BARON, TIDE_KEEPER, BLOOM_THIEF -> new Body(arena, this, Art.enemy(type.id()), 100, 1.3, 6);
      default -> new Body(arena, this, Art.enemy(type.id()), 100, 2.2, 3);
    };
    this.tx = x;
    this.ty = y;
    this.heading = arena.random().nextDouble() * Math.PI * 2;
  }

  void placeBody() {
    this.body.place();
  }

  /** Its body pops flat; the enemy itself is removed by the arena. */
  void fall() {
    this.body.die();
  }

  public EnemyType type() {
    return this.type;
  }

  public double radius() {
    return this.type.role == EnemyType.Role.BOSS ? 60 : 22 * this.grow;
  }

  public double healthShare() {
    return this.health / this.maxHealth;
  }

  public boolean isDead() {
    return this.dead;
  }

  /** Its boss fell: it drops everything and runs off the floor, harmless, then is gone. */
  void flee() {
    this.fleeing = true;
    PainterSprite p = this.arena.painter();
    double dx = this.getX() - p.getX(), dy = this.getY() - p.getY(), d = Math.max(1, Math.hypot(dx, dy));
    this.tx = this.getX() + dx / d * 2000;
    this.ty = this.getY() + dy / d * 2000;
  }

  @Override
  public void run() {
    if (this.arena.isOver() || this.dead) {
      return;
    }
    double dt = 1.0 / 60;
    if (this.fleeing) {
      this.walkTo(this.tx, this.ty, this.type.speed * 2.5);
      if (Math.abs(this.getX()) > ArenaStage.HW + 80 || Math.abs(this.getY()) > ArenaStage.HH + 80) {
        this.dead = true;
        this.fall();
        this.remove();
      }
      return;
    }
    PaintGrid grid = this.arena.grid();
    double mix = this.arena.getRun().stats().mixPower;
    double speed = this.type.speed;
    byte under = grid.at(this.getX(), this.getY());
    if (grid.hasEffect(under, Paint.GREEN)) {
      speed *= Math.max(0.25, 1 - 0.4 * mix);
    }
    if (grid.hasEffect(under, Paint.PURPLE)) {
      this.damage(4 * mix * dt);
      if (this.dead) {
        return;
      }
    }
    switch (this.type.role) {
      case CLEANER -> this.clean(speed);
      case PAINTER -> this.spread(speed);
      case BOSS -> this.boss(speed);
    }
    PainterSprite p = this.arena.painter();
    if (Math.hypot(p.getX() - this.getX(), p.getY() - this.getY()) < this.radius() + 18) {
      p.hurt(this.type.contactDamage);
    }
  }

  private void walkTo(double x, double y, double speed) {
    double dx = x - this.getX(), dy = y - this.getY(), d = Math.hypot(dx, dy);
    if (d < 2) {
      return;
    }
    double step = Math.min(d, speed / 60);
    this.setPosition(this.getX() + dx / d * step, this.getY() + dy / d * step);
    if (Math.abs(dx) > 1) {
      this.setDirection(dx < 0 ? -90 : 90);
    }
  }

  private void clean(double speed) {
    PaintGrid grid = this.arena.grid();
    if (this.type == EnemyType.SPRAY_BOTTLE) {
      this.squirt(speed);
      return; // it cleans from afar, not under itself
    } else if (this.type == EnemyType.FEATHER_DUSTER) {
      this.dust(speed);
    } else if (this.type == EnemyType.SOAP_BUBBLE) {
      this.drift(speed);
    } else if (this.type == EnemyType.VACUUM) {
      this.suck(speed);
    } else if (this.type == EnemyType.SQUEEGEE) {
      // straight runs, bouncing off the walls, aimed at paint now and then
      // aims at paint, wiggles a moment with a warning line, then runs straight and fast
      this.retarget -= 1.0 / 60;
      if (this.retarget <= 0) {
        double[] t = this.arena.findPaint(this.getX(), this.getY(), true);
        this.heading = Math.atan2(t[1] - this.getY(), t[0] - this.getX());
        this.retarget = 2.5;
        this.windup = 0.5;
        this.setDirection(Math.cos(this.heading) < 0 ? -90 : 90);
        double len = 150;
        this.arena.add(new Telegraph(this.arena, this.getX() + Math.cos(this.heading) * len / 2,
            this.getY() - 14 + Math.sin(this.heading) * len / 2, len, 5, 90 - Math.toDegrees(this.heading),
            painter.game.Look.BAD, this.windup));
      }
      if (this.windup > 0) {
        this.windup -= 1.0 / 60;
        this.body.hit(0.03);
        return;
      }
      speed *= 1.5;
      double x = this.getX() + Math.cos(this.heading) * speed / 60, y = this.getY() + Math.sin(this.heading) * speed / 60;
      double hw = ArenaStage.HW - 10, top = ArenaStage.HH - 20, bottom = -ArenaStage.HH + 20;
      if (Math.abs(x) > hw) {
        this.heading = Math.PI - this.heading;
      }
      if (y > top || y < bottom) {
        this.heading = -this.heading;
      }
      this.setPosition(Math.max(-hw, Math.min(hw, x)), Math.max(bottom, Math.min(top, y)));
      this.setDirection(Math.cos(this.heading) < 0 ? -90 : 90);
    } else {
      this.retarget -= 1.0 / 60;
      if (this.retarget <= 0) {
        double[] t = this.arena.findPaint(this.getX(), this.getY(), !this.type.strong);
        this.tx = t[0];
        this.ty = t[1];
        this.retarget = 0.7;
      }
      this.walkTo(this.tx, this.ty, speed);
    }
    double reach = this.type.reach * this.grow;
    int orange = grid.countEffect(this.getX(), this.getY() - 8, reach, Paint.ORANGE);
    int wiped = grid.clean(this.getX(), this.getY() - 8, reach, this.type.strong,
        this.arena.getRun().stats().cleanResist, this.arena.random()::nextDouble);
    if (orange > 0 && wiped > 0) {
      this.damage(Math.min(orange, wiped) * 0.8 * this.arena.getRun().stats().mixPower);
    }
    if (this.type == EnemyType.SPONGE && wiped > 0 && this.grow < 1.8) {
      this.grow = Math.min(1.8, this.grow + wiped * 0.0015);
      this.setSize(100 * this.grow); // the body follows the owner's size
    }
  }

  /**
   * White paint, the enemies' only paint: it clears the painter's paint, wet or dry, except where
   * thick pigment holds (clean resistance). A puff of white shows where it took something.
   */
  private void whiteOut(double x, double y, double radius) {
    int wiped = this.arena.grid().clean(x, y, radius, true, this.arena.getRun().stats().cleanResist,
        this.arena.random()::nextDouble);
    if (wiped > 0 && this.arena.random().nextDouble() < 0.5) {
      this.arena.burst(x, y, painter.game.Look.WHITE, 3, 90);
    }
  }

  /** How often a graffiti kid or a drip bucket sprays a splat of white, in seconds. */
  private static final double SPRAY_EVERY = 0.45;
  private double sprayClock;

  /** After the paint laid down last, in a nervous zigzag. */
  private void dust(double speed) {
    this.retarget -= 1.0 / 60;
    if (this.retarget <= 0) {
      double[] t = this.arena.findFreshPaint(this.getX(), this.getY());
      this.tx = t[0];
      this.ty = t[1];
      this.retarget = 0.5;
    }
    double dx = this.tx - this.getX(), dy = this.ty - this.getY(), d = Math.max(1, Math.hypot(dx, dy));
    double wobble = Math.sin(this.arena.time() * 9 + this.heading * 5) * Math.min(1, d / 60) * 40;
    this.walkTo(this.tx - dy / d * wobble, this.ty + dx / d * wobble, speed);
  }

  /** How far a spray bottle squirts, and how long it aims first. */
  private static final double SQUIRT_RANGE = 230, SQUIRT_AIM = 0.9;
  private double aimX, aimY;

  /** Walks to within range of some paint, away from the painter, aims (a ring warns) and squirts it clean. */
  private void squirt(double speed) {
    if (this.windup > 0) {
      this.windup -= 1.0 / 60;
      this.body.hit(0.02);
      if (this.windup <= 0) {
        this.arena.grid().clean(this.aimX, this.aimY, this.type.reach, false,
            this.arena.getRun().stats().cleanResist, this.arena.random()::nextDouble);
        this.arena.burst(this.aimX, this.aimY, painter.game.Look.rgb(0x8fd3f0), 7, 120);
        painter.game.Sfx.play(this.arena, "pop", 40);
        this.attackClock = 2.6;
      }
      return;
    }
    this.attackClock -= 1.0 / 60;
    this.retarget -= 1.0 / 60;
    if (this.retarget <= 0) {
      double[] t = this.arena.findPaint(this.getX(), this.getY(), true);
      this.aimX = t[0];
      this.aimY = t[1];
      this.retarget = 1.2;
    }
    double d = Math.hypot(this.aimX - this.getX(), this.aimY - this.getY());
    PainterSprite p = this.arena.painter();
    double fromPainter = Math.hypot(p.getX() - this.getX(), p.getY() - this.getY());
    if (fromPainter < 140) {
      // backs off from the painter
      double k = 140 / Math.max(1, fromPainter);
      this.walkTo(p.getX() + (this.getX() - p.getX()) * k, p.getY() + (this.getY() - p.getY()) * k, speed);
    } else if (d > SQUIRT_RANGE) {
      this.walkTo(this.aimX, this.aimY, speed);
    } else if (this.attackClock <= 0 && this.arena.grid().isWet(this.arena.grid().col(this.aimX),
        this.arena.grid().row(this.aimY))) {
      this.windup = SQUIRT_AIM;
      this.setDirection(this.aimX < this.getX() ? -90 : 90);
      this.arena.add(new RingTelegraph(this.arena, this.aimX, this.aimY, this.type.reach, SQUIRT_AIM,
          painter.game.Look.rgb(0x159ada)));
    }
  }

  /** Floats slowly towards paint, bobbing. */
  private void drift(double speed) {
    this.retarget -= 1.0 / 60;
    if (this.retarget <= 0) {
      double[] t = this.arena.findPaint(this.getX(), this.getY(), true);
      this.tx = t[0];
      this.ty = t[1];
      this.retarget = 1.5;
    }
    this.walkTo(this.tx, this.ty + Math.sin(this.arena.time() * 2 + this.heading) * 14, speed);
  }

  /** Paint drops it has swallowed: they come back when it breaks. */
  private int swallowed;

  /** Rolls to paint, and pulls the drops lying near it in, swallowing them. */
  private void suck(double speed) {
    this.retarget -= 1.0 / 60;
    if (this.retarget <= 0) {
      double[] t = this.arena.findPaint(this.getX(), this.getY(), true);
      this.tx = t[0];
      this.ty = t[1];
      this.retarget = 1;
    }
    this.walkTo(this.tx, this.ty, speed);
    for (Drop drop : this.arena.find(Drop.class)) {
      if (drop.pullTowards(this.getX(), this.getY() - 6, 170)) {
        this.swallowed++;
        this.body.hit(0.15);
      }
    }
  }

  /**
   * Its last act as it breaks: a soap bubble washes the wet paint around it (and a big one splits
   * in two small ones). Returns whether it leaves the painter's paint behind, as cleaners do.
   */
  boolean breakUp() {
    if (this.type == EnemyType.SOAP_BUBBLE) {
      double r = 58 * this.grow;
      this.arena.grid().clean(this.getX(), this.getY() - 8, r, false, this.arena.getRun().stats().cleanResist,
          this.arena.random()::nextDouble);
      this.arena.burst(this.getX(), this.getY(), painter.game.Look.rgb(0xbfe9f5), 12, 200);
      if (this.grow >= 1) {
        for (int side = -1; side <= 1; side += 2) {
          Enemy small = new Enemy(this.arena, this.type, this.getX() + side * 24, this.getY(), this.healthScale * 0.5);
          small.grow = 0.6;
          small.setSize(60);
          this.arena.spawn(small);
        }
      }
      return false;
    }
    for (int i = 0; i < this.swallowed; i++) {
      this.arena.add(new Drop(this.arena, this.getX(), this.getY()));
    }
    return true;
  }

  private void spread(double speed) {
    PainterSprite p = this.arena.painter();
    double dx = this.getX() - p.getX(), dy = this.getY() - p.getY(), d = Math.hypot(dx, dy);
    this.retarget -= 1.0 / 60;
    if (d < 150) {
      // runs away from the painter
      double hw = ArenaStage.HW - 30, hh = ArenaStage.HH - 30;
      this.tx = Math.max(-hw, Math.min(hw, this.getX() + dx / d * 120));
      this.ty = Math.max(-hh, Math.min(hh, this.getY() + dy / d * 120));
    } else if (this.retarget <= 0 || Math.hypot(this.tx - this.getX(), this.ty - this.getY()) < 6) {
      if (this.type == EnemyType.DRIP_BUCKET) {
        double[] t = this.arena.findPaint(this.getX(), this.getY(), false);
        this.tx = t[0];
        this.ty = t[1];
      } else {
        this.tx = (this.arena.random().nextDouble() * 2 - 1) * (ArenaStage.HW - 30);
        this.ty = (this.arena.random().nextDouble() * 2 - 1) * (ArenaStage.HH - 30);
      }
      this.retarget = 2;
    }
    this.walkTo(this.tx, this.ty, speed);
    // sprays a splat of white now and then: the painting under it is gone, wet or dry
    this.sprayClock -= 1.0 / 60;
    if (this.sprayClock <= 0) {
      this.sprayClock = SPRAY_EVERY;
      this.whiteOut(this.getX(), this.getY() - 10, this.type.reach * 1.3);
    }
  }

  private void boss(double speed) {
    switch (this.type) {
      case DOT_QUEEN -> this.dotQueen(speed);
      case SMUDGER -> this.smudger(speed);
      case CRITIC -> this.critic(speed);
      case GRID_MASTER -> this.gridMaster(speed);
      case STAMP_BARON, TIDE_KEEPER, BLOOM_THIEF -> this.sequenceBoss(speed);
      default -> throw new IllegalStateException("Not a boss: " + this.type);
    }
  }

  double warningLeft(BossAttack.Mark mark) {
    return this.dead || this.arena.isOver() || this.sequence == null ? 0 : mark.delay() - this.sequenceTime;
  }

  /** Stop advancing during the warning so the painter can use the gaps. */
  private void sequenceBoss(double speed) {
    PainterSprite p = this.arena.painter();
    this.attackClock -= 1.0 / 60;
    if (this.sequence == null) {
      this.walkTo(p.getX(), p.getY(), speed);
      if (this.attackClock > 0) {
        return;
      }
      this.sequence = BossAttack.plan(this.type, this.arena.grid(), p.getX(), p.getY() - 20,
          this.attacks++, this.healthShare());
      this.attackClock = this.sequence.cooldown();
      this.sequenceTime = 0;
      this.nextMark = 0;
      for (BossAttack.Mark mark : this.sequence.marks()) {
        this.arena.add(new MarkWarning(this, mark));
      }
      return;
    }
    this.sequenceTime += 1.0 / 60;
    boolean landed = false, hit = false;
    var marks = this.sequence.marks();
    while (this.nextMark < marks.size() && marks.get(this.nextMark).delay() <= this.sequenceTime + 1e-9) {
      BossAttack.Mark mark = marks.get(this.nextMark++);
      this.arena.grid().strike(mark, this.arena.getRun().stats().cleanResist, this.arena.random()::nextDouble);
      hit |= mark.covers(p.getX(), p.getY() - 20);
      landed = true;
      this.arena.burst(mark.x(), mark.y(), MarkWarning.colour(mark), 6, 150);
    }
    if (hit) {
      p.hurt(this.sequence.stress());
    }
    if (landed) {
      this.arena.shake(4);
      painter.game.Sfx.play(this.arena, this.type == EnemyType.TIDE_KEEPER ? "stripe" : "pop", 65);
    }
    if (this.nextMark == marks.size()) {
      this.sequence = null;
    }
  }

  /** How much faster a boss attacks as it loses health: 1 at full health, up to 2. */
  private double fury() {
    return 1 + (1 - this.healthShare());
  }

  /** Walks after the painter and rules lines of purple through them. */
  private void gridMaster(double speed) {
    PainterSprite p = this.arena.painter();
    this.walkTo(p.getX(), p.getY(), speed);
    this.whiteOut(this.getX(), this.getY() - 30, this.type.reach);
    this.attackClock -= 1.0 / 60;
    if (this.attackClock <= 0 && !this.waiting()) {
      this.announceStripes(this.arena.random().nextBoolean(), false);
      this.attackClock = Math.max(1.8, 4 / this.fury());
    }
    this.land();
  }

  /** Floats after the painter and rains rings of purple dots on them. */
  private void dotQueen(double speed) {
    PainterSprite p = this.arena.painter();
    this.walkTo(p.getX(), p.getY(), speed);
    this.whiteOut(this.getX(), this.getY() - 30, this.type.reach);
    this.attackClock -= 1.0 / 60;
    if (this.attackClock <= 0 && !this.waiting()) {
      this.announceDots(3 + (int) Math.round(2 * (this.fury() - 1)), 150);
      this.attackClock = Math.max(1.9, 3.4 / this.fury());
    }
    this.land();
  }

  /** Wipes as it walks; now and then aims a dash through the painter that rubs a wide strip clean. */
  private void smudger(double speed) {
    PainterSprite p = this.arena.painter();
    PaintGrid grid = this.arena.grid();
    if (this.dashLeft > 0) {
      // the dash: fast and straight, wiping everything under it, dry paint too
      double step = Math.min(this.dashLeft, 720.0 / 60);
      double x = this.getX() + Math.cos(this.heading) * step, y = this.getY() + Math.sin(this.heading) * step;
      this.setPosition(Math.max(-ArenaStage.HW + 30, Math.min(ArenaStage.HW - 30, x)),
          Math.max(-ArenaStage.HH + 30, Math.min(ArenaStage.HH - 30, y)));
      this.dashLeft = this.getX() == x && this.getY() == y ? this.dashLeft - step : 0;
      grid.clean(this.getX(), this.getY() - 10, DASH_REACH, true, this.arena.getRun().stats().cleanResist,
          this.arena.random()::nextDouble);
      if (this.dashLeft <= 0) {
        this.arena.shake(5);
      }
      return;
    }
    if (this.windup > 0) {
      this.windup -= 1.0 / 60;
      if (this.windup <= 0) {
        this.dashLeft = this.dashLength;
        painter.game.Sfx.play(this.arena, "stripe", 60);
      }
      return;
    }
    this.walkTo(p.getX(), p.getY(), speed);
    grid.clean(this.getX(), this.getY() - 10, this.type.reach, true, this.arena.getRun().stats().cleanResist,
        this.arena.random()::nextDouble);
    this.attackClock -= 1.0 / 60;
    if (this.attackClock <= 0) {
      // aims through the painter, on to the far side
      this.heading = Math.atan2(p.getY() - this.getY(), p.getX() - this.getX());
      this.dashLength = Math.hypot(p.getX() - this.getX(), p.getY() - this.getY()) + 220;
      this.windup = 0.9;
      double len = this.dashLength;
      this.arena.add(new Telegraph(this.arena, this.getX() + Math.cos(this.heading) * len / 2,
          this.getY() - 10 + Math.sin(this.heading) * len / 2, len, DASH_REACH * 2, 90 - Math.toDegrees(this.heading),
          painter.game.Look.BAD, this.windup));
      this.setDirection(Math.cos(this.heading) < 0 ? -90 : 90);
      this.attackClock = Math.max(2.2, 4 / this.fury());
    }
  }

  /** Lines, dots and cleaners called in, one after the other. */
  private void critic(double speed) {
    PainterSprite p = this.arena.painter();
    this.walkTo(p.getX(), p.getY(), speed);
    this.whiteOut(this.getX(), this.getY() - 30, this.type.reach);
    this.attackClock -= 1.0 / 60;
    if (this.attackClock <= 0 && !this.waiting()) {
      switch (this.attacks++ % 3) {
        case 0 -> this.announceStripes(true, true);
        case 1 -> this.announceDots(3 + (int) Math.round(2 * (this.fury() - 1)), 130);
        default -> {
          for (int i = 0; i < 2; i++) {
            double x = (this.arena.random().nextDouble() * 2 - 1) * (ArenaStage.HW - 60);
            double y = (this.arena.random().nextDouble() * 2 - 1) * (ArenaStage.HH - 60);
            this.arena.add(new SpawnMarker(this.arena, i == 0 ? EnemyType.MOP : EnemyType.SQUEEGEE, x, y,
                this.healthScale));
          }
        }
      }
      this.attackClock = Math.max(1.6, 3 / this.fury());
    }
    this.land();
  }

  /** Whether an announced attack has yet to land. */
  private boolean waiting() {
    return this.stripeWait >= 0 || this.dotsWait >= 0;
  }

  /** A ruler-straight line through the painter, across or down, or both; it lands a moment later. */
  private void announceStripes(boolean across, boolean both) {
    PainterSprite p = this.arena.painter();
    this.stripeAcross = across || both;
    this.stripeDown = !across || both;
    this.stripeY = p.getY() - 20;
    this.stripeX = p.getX();
    this.stripeWait = 0.9;
    if (this.stripeAcross) {
      this.arena.add(new Telegraph(this.arena, 0, this.stripeY, ArenaStage.W, 14, 90, painter.game.Look.ENEMY,
          this.stripeWait));
    }
    if (this.stripeDown) {
      this.arena.add(new Telegraph(this.arena, this.stripeX, 0, ArenaStage.H, 14, 0, painter.game.Look.ENEMY,
          this.stripeWait));
    }
  }

  /** Rings where purple dots will fall: one on the painter, the rest around. */
  private void announceDots(int n, double spread) {
    PainterSprite p = this.arena.painter();
    this.dots.clear();
    for (int i = 0; i < n; i++) {
      double a = this.arena.random().nextDouble() * Math.PI * 2;
      double d = i == 0 ? 0 : spread * (0.4 + 0.6 * this.arena.random().nextDouble());
      double x = Math.max(-ArenaStage.HW + 20, Math.min(ArenaStage.HW - 20, p.getX() + Math.cos(a) * d));
      double y = Math.max(-ArenaStage.HH + 20, Math.min(ArenaStage.HH - 20, p.getY() - 20 + Math.sin(a) * d));
      this.dots.add(new double[] {x, y});
      this.arena.add(new RingTelegraph(this.arena, x, y, DOT_RADIUS, 1.0));
    }
    this.dotsWait = 1.0;
  }

  /** Lands what was announced, when its moment comes. */
  private void land() {
    PainterSprite p = this.arena.painter();
    PaintGrid grid = this.arena.grid();
    if (this.stripeWait >= 0) {
      this.stripeWait -= 1.0 / 60;
      if (this.stripeWait < 0) {
        for (double t = -ArenaStage.HW; t <= ArenaStage.HW; t += 8) {
          if (this.stripeAcross) {
            this.whiteOut(t, this.stripeY, 9);
          }
          if (this.stripeDown && Math.abs(t) <= ArenaStage.HH) {
            this.whiteOut(this.stripeX, t, 9);
          }
        }
        if ((this.stripeAcross && Math.abs(p.getY() - 20 - this.stripeY) < 18)
            || (this.stripeDown && Math.abs(p.getX() - this.stripeX) < 18)) {
          p.hurt(4);
        }
        this.arena.shake(6);
        painter.game.Sfx.play(this.arena, "stripe", 60);
      }
    }
    if (this.dotsWait >= 0) {
      this.dotsWait -= 1.0 / 60;
      if (this.dotsWait < 0) {
        boolean hit = false;
        for (double[] d : this.dots) {
          this.whiteOut(d[0], d[1], DOT_RADIUS);
          this.arena.burst(d[0], d[1], painter.game.Look.WHITE, 5, 160);
          hit |= Math.hypot(p.getX() - d[0], p.getY() - 20 - d[1]) < DOT_RADIUS + 6;
        }
        if (hit) {
          p.hurt(4);
        }
        this.arena.shake(5);
        painter.game.Sfx.play(this.arena, "pop", 70);
      }
    }
  }

  public void damage(double amount) {
    if (this.dead) {
      return;
    }
    this.health -= amount;
    if (amount >= 1) {
      painter.game.Sfx.play(this.arena, "hit", 25);
    }
    this.body.hit(amount >= 1 ? 0.35 : 0.08);
    if (this.health <= 0) {
      this.dead = true;
      this.arena.enemyDied(this);
    }
  }

  /** Paint drops it leaves where it falls. */
  public void dropLoot() {
    for (int i = 0; i < this.type.drops; i++) {
      this.arena.add(new Drop(this.arena, this.getX(), this.getY()));
    }
  }
}
