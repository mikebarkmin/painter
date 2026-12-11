package painter.game.arena;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import painter.core.Run;
import painter.core.Stats;
import painter.game.Art;

/** The player: walks with WASD or the arrow keys and faces the mouse pointer. */
public final class PainterSprite extends Sprite {

  private final ArenaStage arena;
  private double hurtTimer;
  private boolean still = true;
  private final Body body;

  public PainterSprite(ArenaStage arena) {
    this.arena = arena;
    this.disableHitbox();
    this.body = new Body(arena, this, Art.character(arena.getRun().character().id), 80, 3.2, 5);
  }

  /** Puts the painter's body on the stage, after the painter. */
  void placeBody() {
    this.body.place();
  }

  public boolean isStandingStill() {
    return this.still;
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    Stats s = this.arena.getRun().stats();
    double dx = 0, dy = 0;
    if (this.isKeyPressed(KeyCode.A) || this.isKeyPressed(KeyCode.LEFT)) {
      dx--;
    }
    if (this.isKeyPressed(KeyCode.D) || this.isKeyPressed(KeyCode.RIGHT)) {
      dx++;
    }
    if (this.isKeyPressed(KeyCode.W) || this.isKeyPressed(KeyCode.UP)) {
      dy++;
    }
    if (this.isKeyPressed(KeyCode.S) || this.isKeyPressed(KeyCode.DOWN)) {
      dy--;
    }
    this.still = dx == 0 && dy == 0;
    if (!this.still) {
      double len = Math.hypot(dx, dy), step = s.speed / 60;
      double x = this.getX() + dx / len * step, y = this.getY() + dy / len * step;
      this.setPosition(Math.max(-460, Math.min(460, x)), Math.max(-250, Math.min(150, y)));
      if (s.footTrail > 0) {
        this.arena.grid().paint(this.getX(), this.getY() - 26, s.footTrail, this.arena.getRun().mainColor(), s.dryTime);
      }
    }
    this.setDirection(this.getMouseX() < this.getX() ? -90 : 90);
    if (this.hurtTimer > 0) {
      this.hurtTimer -= 1.0 / 60;
      this.setTransparency(((int) (this.hurtTimer * 12)) % 2 == 0 ? 0 : 60);
    } else {
      this.setTransparency(0);
    }
  }

  /** Takes a hit unless it was hit a moment ago. */
  public void hurt(double damage) {
    if (this.hurtTimer > 0 || this.arena.isOver()) {
      return;
    }
    Run run = this.arena.getRun();
    run.setHealth(run.health() - run.stats().damageTaken(damage));
    this.hurtTimer = 0.7;
    this.body.hit(0.6);
    this.arena.shake(7);
    painter.game.Sfx.play(this.arena, "hurt", 70);
    if (run.health() <= 0) {
      this.arena.painterFell();
    }
  }
}
