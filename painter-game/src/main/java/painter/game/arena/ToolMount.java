package painter.game.arena;

import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;
import painter.core.Run;
import painter.core.Tool;
import painter.core.ToolType;
import painter.game.Art;
import painter.game.Look;

/**
 * A tool floating on a ring around the painter. The tools share the ring evenly, follow the
 * painter with a little lag, bob gently, turn smoothly toward the mouse pointer and fire from
 * their tip whenever they are ready, kicking back a little. A roller paints wherever it floats.
 */
public final class ToolMount extends Sprite {

  /** The ring the tools float on, in stage pixels. */
  static final double RING_X = 56, RING_Y = 48;

  private final ArenaStage arena;
  private final Tool tool;
  private final int slot, slots;
  private double cooldown;
  private double aim; // degrees, counterclockwise from right
  private double kick, pulse;
  private final double size;
  private double fx, fy; // where the tool floats, before bobbing and kick
  private boolean placed;

  public ToolMount(ArenaStage arena, Tool tool, int slot, int slots) {
    this.arena = arena;
    this.tool = tool;
    this.slot = slot;
    this.slots = slots;
    this.addCostume(tool.type().id(), Art.tool(tool.type().id()));
    this.setTint(Look.lighter(Look.of(tool.color()), 0.25));
    this.size = 56 + 8 * tool.tier();
    this.setSize(this.size);
    this.disableHitbox();
    this.setRotationStyle(RotationStyle.ALL_AROUND_UPRIGHT);
    this.cooldown = 0.15 * slot;
  }

  /** Where this tool's place on the ring is, as an angle: the tools share the ring evenly. */
  private double slotAngle() {
    // one tool sits to the right; more spread out from there, like the points of a polygon
    return Math.toRadians(-20 + this.slot * 360.0 / Math.max(1, this.slots));
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    PainterSprite p = this.arena.painter();
    double a = this.slotAngle();
    double tx = p.getX() + Math.cos(a) * RING_X, ty = p.getY() - 6 + Math.sin(a) * RING_Y;
    if (!this.placed) {
      this.fx = tx;
      this.fy = ty;
      this.placed = true;
    }
    // follow with a little lag, so the ring sways when the painter walks
    this.fx += (tx - this.fx) * 0.3;
    this.fy += (ty - this.fy) * 0.3;

    // turn toward the mouse pointer, smoothly
    double want = Math.toDegrees(Math.atan2(this.getMouseY() - this.fy, this.getMouseX() - this.fx));
    double diff = ((want - this.aim) % 360 + 540) % 360 - 180;
    this.aim += diff * 0.35;
    double rad = Math.toRadians(this.aim);

    double bob = Math.sin(this.arena.time() * 4 + this.slot * 1.7) * 2.5;
    this.kick *= 0.8;
    this.pulse *= 0.8;
    this.setSize(this.size * (1 + 0.22 * this.pulse));
    this.setPosition(this.fx - Math.cos(rad) * this.kick, this.fy + bob - Math.sin(rad) * this.kick);
    this.setDirection(90 - this.aim);

    if (this.tool.type() == ToolType.ROLLER) {
      this.roll();
      return;
    }
    this.cooldown -= 1.0 / 60;
    if (this.cooldown <= 0) {
      this.fire();
      this.pulse = 1;
      this.cooldown += this.tool.cooldown(this.arena.getRun().stats(), p.isStandingStill());
    }
  }

  /** The tip of the tool, where shots leave it. */
  private double tipX() {
    return this.getX() + Math.cos(Math.toRadians(this.aim)) * 18;
  }

  private double tipY() {
    return this.getY() + Math.sin(Math.toRadians(this.aim)) * 18;
  }

  private void roll() {
    Run run = this.arena.getRun();
    double bonus = run.colorBonus(this.tool.color());
    double r = this.tool.splash(run.stats(), bonus);
    this.arena.grid().paint(this.getX(), this.getY(), r, this.tool.color(), this.tool.dryTime(run.stats(), bonus));
    this.cooldown -= 1.0 / 60;
    if (this.cooldown <= 0) {
      this.arena.hitEnemies(this.getX(), this.getY(), r, this.tool.damage(run.stats(), bonus));
      this.cooldown += this.tool.cooldown(run.stats(), false);
    }
  }

  private void fire() {
    Run run = this.arena.getRun();
    double bonus = run.colorBonus(this.tool.color());
    double splash = this.tool.splash(run.stats(), bonus);
    double damage = this.tool.damage(run.stats(), bonus);
    double dry = this.tool.dryTime(run.stats(), bonus);
    double range = this.tool.range();
    double toMouse = Math.hypot(this.getMouseX() - this.tipX(), this.getMouseY() - this.tipY());
    ToolType type = this.tool.type();
    painter.game.Sfx.play(this.arena, "spray", type.pattern == ToolType.Pattern.CONE ? 18 : 12);
    switch (type.pattern) {
      case CONE -> {
        for (int i = -1; i <= 1; i++) {
          double spread = this.arena.random().nextDouble() * 6 - 3;
          this.shoot(this.aim + i * 14 + spread, range * (0.75 + this.arena.random().nextDouble() * 0.25), splash,
              damage, dry, false, false);
        }
        this.kick = 4;
      }
      case LOB -> {
        this.shoot(this.aim, Math.max(60, Math.min(range, toMouse)), splash, damage, dry, true, false);
        this.kick = 10;
      }
      case SHOT -> {
        this.shoot(this.aim, range, splash, damage, dry, false, type == ToolType.BRUSH);
        this.kick = type == ToolType.PIPETTE ? 12 : 6;
      }
      case TRAIL -> {}
    }
  }

  private void shoot(double angle, double distance, double splash, double damage, double dry, boolean lob,
      boolean trail) {
    this.arena.add(new Shot(this.arena, this.tool.color(), this.tipX(), this.tipY(), angle, distance,
        this.tool.type().speed, splash, damage, dry, lob, trail));
  }
}
