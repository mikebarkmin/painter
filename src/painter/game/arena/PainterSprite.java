package painter.game.arena;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import painter.core.Run;
import painter.core.Stats;
import painter.core.WaveEffects;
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
    if (s.regen > 0) {
      Run run = this.arena.getRun();
      run.setHealth(Math.min(s.maxHealth, run.health() + s.regen / 60));
    }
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
    this.body.setTense(this.arena.precise());
    if (!this.still) {
      byte under = this.arena.grid().at(this.getX(), this.getY());
      double len = Math.hypot(dx, dy), step = this.arena.effects.speed(under) * WaveEffects.speedScale(this.arena.steadying()) / 60;
      double x = this.getX() + dx / len * step, y = this.getY() + dy / len * step;
      double hw = ArenaStage.HW - 20, hh = ArenaStage.HH;
      this.setPosition(Math.max(-hw, Math.min(hw, x)), Math.max(-hh + 30, Math.min(hh - 24, y)));
      if (s.footTrail > 0 && this.arena.selectedColour() != painter.core.Paint.WHITE) { // white steps would wipe the floor
        this.arena.grid().paint(this.getX(), this.getY() - 26, s.footTrail, this.arena.selectedColour(), s.dryTime);
      }
    }
    this.setDirection(this.getMouseX() < this.getX() ? -90 : 90);
    if (this.arena.effects.ghost()) {
      this.setTransparency(45 + 15 * Math.sin(this.arena.time() * 10));
    } else if (this.hurtTimer > 0) {
      this.hurtTimer -= 1.0 / 60;
      this.setTransparency(((int) (this.hurtTimer * 12)) % 2 == 0 ? 0 : 60);
    } else {
      this.setTransparency(0);
    }
  }

  /** Takes a hit unless it was hit a moment ago. */
  public void hurt(double damage) {
    if (this.hurtTimer > 0 || this.arena.effects.ghost() || this.arena.isOver()) {
      return;
    }
    Run run = this.arena.getRun();
    if (run.stats().dodges(this.arena.random().nextDouble())) {
      // dodged: a hop aside and a short grace, no harm done
      this.hurtTimer = 0.4;
      this.body.hit(0.25);
      this.arena.burst(this.getX(), this.getY() - 10, painter.game.Look.WHITE, 5, 120);
      painter.game.Sfx.play(this.arena, "click", 50);
      return;
    }
    double taken = run.stats().damageTaken(damage);
    if (this.arena.effects.hit(taken)) {
      this.arena.burst(this.getX(), this.getY(), painter.game.Look.CALM, 12, 160);
    }
    this.arena.noteHurt();
    // the harder the hit for this painter, the darker the arena
    this.arena.flashHurt(0.55 + 0.45 * Math.min(1, taken / (run.stats().maxHealth * 0.25)));
    this.hurtTimer = this.arena.effects.ghost() ? 0 : 0.7;
    this.body.hit(0.6);
    this.arena.shake(7);
    painter.game.Sfx.play(this.arena, "hurt", 70);
    if (run.health() <= 0) {
      this.arena.painterFell();
    }
  }
}
