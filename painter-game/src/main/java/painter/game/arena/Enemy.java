package painter.game.arena;

import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;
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
  private double flash;
  private double stripeClock = 3;
  private boolean dead;

  public Enemy(ArenaStage arena, EnemyType type, double x, double y, double healthScale) {
    this.arena = arena;
    this.type = type;
    this.maxHealth = type.health * healthScale;
    this.health = this.maxHealth;
    this.addCostume(type.id(), Art.enemy(type.id()));
    this.setRotationStyle(RotationStyle.LEFT_RIGHT);
    this.setPosition(x, y);
    this.tx = x;
    this.ty = y;
    this.heading = arena.random().nextDouble() * Math.PI * 2;
  }

  public EnemyType type() {
    return this.type;
  }

  public double radius() {
    return this.type == EnemyType.GRID_MASTER ? 60 : 22 * this.grow;
  }

  public double healthShare() {
    return this.health / this.maxHealth;
  }

  public boolean isDead() {
    return this.dead;
  }

  @Override
  public void run() {
    if (this.arena.isOver() || this.dead) {
      return;
    }
    double dt = 1.0 / 60;
    PaintGrid grid = this.arena.grid();
    double mix = this.arena.getRun().stats().mixPower;
    double speed = this.type.speed;
    byte under = grid.at(this.getX(), this.getY());
    if (under == Paint.GREEN.mask) {
      speed *= Math.max(0.25, 1 - 0.4 * mix);
    } else if (under == Paint.PURPLE.mask) {
      this.damage(4 * mix * dt);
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
    if (this.flash > 0) {
      this.flash -= dt;
      this.setColorEffect(this.flash > 0 ? 40 : 0);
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
    if (this.type == EnemyType.SQUEEGEE) {
      // straight runs, bouncing off the walls, aimed at paint now and then
      this.retarget -= 1.0 / 60;
      if (this.retarget <= 0) {
        double[] t = this.arena.findPaint(this.getX(), this.getY(), true);
        this.heading = Math.atan2(t[1] - this.getY(), t[0] - this.getX());
        this.retarget = 2.5;
      }
      double x = this.getX() + Math.cos(this.heading) * speed / 60, y = this.getY() + Math.sin(this.heading) * speed / 60;
      if (Math.abs(x) > 470) {
        this.heading = Math.PI - this.heading;
      }
      if (y > 200 || y < -260) {
        this.heading = -this.heading;
      }
      this.setPosition(Math.max(-470, Math.min(470, x)), Math.max(-260, Math.min(200, y)));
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
    int orange = grid.count(this.getX(), this.getY() - 8, reach, (byte) Paint.ORANGE.mask);
    int wiped = grid.clean(this.getX(), this.getY() - 8, reach, this.type.strong,
        this.arena.getRun().stats().cleanResist, this.arena.random()::nextDouble);
    if (orange > 0 && wiped > 0) {
      this.damage(Math.min(orange, wiped) * 0.8 * this.arena.getRun().stats().mixPower);
    }
    if (this.type == EnemyType.SPONGE && wiped > 0 && this.grow < 1.8) {
      this.grow = Math.min(1.8, this.grow + wiped * 0.0015);
      this.setSize(100 * this.grow);
    }
  }

  private void spread(double speed) {
    PainterSprite p = this.arena.painter();
    double dx = this.getX() - p.getX(), dy = this.getY() - p.getY(), d = Math.hypot(dx, dy);
    this.retarget -= 1.0 / 60;
    if (d < 150) {
      // runs away from the painter
      this.tx = Math.max(-450, Math.min(450, this.getX() + dx / d * 120));
      this.ty = Math.max(-240, Math.min(195, this.getY() + dy / d * 120));
    } else if (this.retarget <= 0 || Math.hypot(this.tx - this.getX(), this.ty - this.getY()) < 6) {
      if (this.type == EnemyType.DRIP_BUCKET) {
        double[] t = this.arena.findPaint(this.getX(), this.getY(), false);
        this.tx = t[0];
        this.ty = t[1];
      } else {
        this.tx = this.arena.random().nextDouble() * 900 - 450;
        this.ty = this.arena.random().nextDouble() * 430 - 240;
      }
      this.retarget = 2;
    }
    this.walkTo(this.tx, this.ty, speed);
    this.arena.grid().paintEnemy(this.getX(), this.getY() - 10, this.type.reach, 3, false);
  }

  private void boss(double speed) {
    PainterSprite p = this.arena.painter();
    this.walkTo(p.getX(), p.getY(), speed);
    PaintGrid grid = this.arena.grid();
    grid.paintEnemy(this.getX(), this.getY() - 30, this.type.reach, 3, true);
    this.stripeClock -= 1.0 / 60;
    if (this.stripeClock <= 0) {
      // the Grid Master draws a ruler-straight line of rival paint across the whole floor
      boolean across = this.arena.random().nextBoolean();
      for (double t = -480; t <= 480; t += 8) {
        if (across) {
          grid.paintEnemy(t, this.getY(), 9, 4, true);
        } else if (Math.abs(t) <= 270) {
          grid.paintEnemy(this.getX(), t, 9, 4, true);
        }
      }
      painter.game.Sfx.play(this.arena, "stripe", 60);
      this.stripeClock = Math.max(1.8, 4 - (1 - this.healthShare()) * 2);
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
    this.flash = 0.08;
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
