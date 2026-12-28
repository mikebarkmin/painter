package painter.game.arena;

import org.openpatch.scratch.Layer;
import org.openpatch.scratch.RotationStyle;
import org.openpatch.scratch.Sprite;
import java.util.List;
import painter.core.Paint;
import painter.core.Run;
import painter.core.Tool;
import painter.core.ToolType;
import painter.core.WaveEffects;
import painter.game.Art;
import painter.game.Look;

/**
 * A tool floating on a ring around the painter. The tools share the ring evenly, in the order the
 * player arranged them in the shop, and the ring turns with the mouse pointer, the first tool
 * between the painter and the pointer. Every tool aims at the pointer and paints while the mouse
 * button is held, from its tip, kicking back a little. They follow the painter with a little lag
 * and bob gently. A roller paints wherever it floats.
 */
public final class ToolMount extends Sprite {

  /** The ring the tools float on, in stage pixels. */
  static final double RING_X = 56, RING_Y = 48;

  private final ArenaStage arena;
  private final Tool tool;
  private final int slot, slots;
  private double cooldown;
  private double rollWidth = 1;
  private double aim; // degrees, counterclockwise from right
  private double ring; // where on the ring the tool sits, in radians: the pointer's direction for the first
  private double kick, pulse;
  private final double size;
  private double fx, fy; // where the tool floats, before bobbing and kick
  /** The colour the tool is tinted in. */
  private Paint tinted;

  public ToolMount(ArenaStage arena, Tool tool, int slot, int slots) {
    this.arena = arena;
    this.tool = tool;
    this.slot = slot;
    this.slots = slots;
    this.setLayer(Layer.FOREGROUND);
    this.addCostume(tool.type().id(), Art.tool(tool.type().id()));
    this.size = 56 + 8 * tool.tier();
    this.setSize(this.size);
    this.disableHitbox();
    this.setRotationStyle(RotationStyle.ALL_AROUND_UPRIGHT);
    this.cooldown = 0.15 * slot;
    // on its place from the start: a sprite is drawn once before it first runs
    PainterSprite p = arena.painter();
    this.ring = this.slotOffset();
    this.aim = Math.toDegrees(this.ring);
    this.fx = p.getX() + Math.cos(this.ring) * RING_X;
    this.fy = p.getY() - 6 + Math.sin(this.ring) * RING_Y;
    this.setPosition(this.fx, this.fy);
  }

  /** How far this tool sits round the ring from the first, which faces the pointer. */
  private double slotOffset() {
    return this.slot * 2 * Math.PI / Math.max(1, this.slots);
  }

  @Override
  public void run() {
    if (this.arena.isOver()) {
      return;
    }
    PainterSprite p = this.arena.painter();
    // the ring turns, smoothly, so that the first tool faces the pointer
    double toPointer = Math.atan2(this.getMouseY() - (p.getY() - 6), this.getMouseX() - p.getX());
    double want0 = toPointer + this.slotOffset();
    double turn = Math.atan2(Math.sin(want0 - this.ring), Math.cos(want0 - this.ring));
    this.ring += turn * 0.3;
    double a = this.ring;
    double tx = p.getX() + Math.cos(a) * RING_X, ty = p.getY() - 6 + Math.sin(a) * RING_Y;
    // follow with a little lag, so the ring sways when the painter walks
    this.fx += (tx - this.fx) * 0.3;
    this.fy += (ty - this.fy) * 0.3;

    // every tool turns toward the pointer from its place on the ring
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

    // tinted in the colour it paints now (the four-colour pen is drawn in its colours)
    Paint colour = this.colour();
    if (colour != this.tinted && !this.tool.type().anyColour()) {
      this.tinted = colour;
      this.setTint(Look.lighter(Look.of(colour), 0.25));
    }
    if (!this.arena.isPainting()) {
      // loaded and ready: the first stroke comes the moment the button goes down
      this.cooldown = Math.max(this.cooldown - 1.0 / 60, 0);
      return;
    }
    if (this.tool.type().pattern == ToolType.Pattern.TRAIL) {
      this.roll();
      return;
    }
    this.cooldown -= 1.0 / 60;
    if (this.cooldown <= 0) {
      this.fire();
      this.pulse = 1;
      this.cooldown += this.tool.cooldown(this.arena.getRun().stats(), p.isStandingStill())
          / this.arena.effects.rate(this.arena.time());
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
    double dry = this.tool.dryTime(run.stats());
    this.cooldown -= 1.0 / 60;
    boolean strike = this.cooldown <= 0;
    double radius = this.tool.splash(run.stats());
    double damage = this.tool.damage(run.stats());
    if (strike) {
      WaveEffects.Stroke stroke = this.arena.effects.stroke(false);
      this.rollWidth = stroke.splash();
      damage *= stroke.damage();
      this.cooldown += this.tool.cooldown(run.stats(), false) / this.arena.effects.rate(this.arena.time());
    }
    radius *= this.rollWidth * WaveEffects.radiusScale(this.arena.steadying());
    this.rollAt(this.getX(), this.getY(), radius, dry, strike, damage);
    if (this.arena.effects.mirrored()) {
      var twin = WaveEffects.reflect(this.getX(), this.getY(), 0, radius, damage);
      this.rollAt(twin.x(), twin.y(), twin.radius(), dry, strike, twin.damage());
    }
  }

  /** Where the tool last rolled, and the way it was going. */
  private double rolledX, rolledY, rollAngle;

  private void rollAt(double x, double y, double radius, double dry, boolean strike, double damage) {
    // the band runs the way the tool moves
    double dx = x - this.rolledX, dy = y - this.rolledY;
    if (dx * dx + dy * dy > 0.25) {
      this.rollAngle = Math.toDegrees(Math.atan2(dy, dx));
    }
    this.rolledX = x;
    this.rolledY = y;
    this.arena.grid().paint(x, y, radius, this.colour(), dry, null, this.tool.type().technique, this.rollAngle);
    if (strike) {
      this.arena.hitEnemies(x, y, radius, damage);
    }
  }

  private void fire() {
    Run run = this.arena.getRun();
    WaveEffects.Stroke stroke = this.arena.effects.stroke(this.arena.random().nextDouble() < run.stats().crit);
    double splash = this.tool.splash(run.stats()) * stroke.splash();
    double damage = this.tool.damage(run.stats()) * stroke.damage();
    double dry = this.tool.dryTime(run.stats());
    double range = this.tool.range(run.stats()) * this.arena.effects.range(this.arena.picked());
    double width = this.arena.effects.spread(this.arena.picked());
    splash *= WaveEffects.radiusScale(this.arena.steadying());
    width *= WaveEffects.spreadScale(this.arena.steadying());
    if (stroke.damage() > 1) {
      this.arena.burst(this.tipX(), this.tipY(), painter.game.Look.GOLD, 6, 140);
    }
    double toMouse = Math.hypot(this.getMouseX() - this.tipX(), this.getMouseY() - this.tipY());
    ToolType type = this.tool.type();
    painter.game.Sfx.play(this.arena, "spray", type.pattern == ToolType.Pattern.CONE ? 18 : 12);
    switch (type.pattern) {
      case CONE -> {
        int n = type.drops();
        for (int k = 0; k < n; k++) {
          double i = k - (n - 1) / 2.0;
          double spread = this.arena.random().nextDouble() * 6 - 3;
          this.shoot(this.aim + (i * type.spread() + spread) * width, range * (0.75 + this.arena.random().nextDouble() * 0.25), splash,
              damage, dry, false, false);
        }
        this.kick = 4;
      }
      case LOB -> {
        this.shoot(this.aim, Math.max(60, Math.min(range, toMouse)), splash, damage, dry, true, false);
        this.kick = 10;
      }
      case SHOT -> {
        this.shoot(this.aim, range, splash, damage, dry, false, false);
        this.kick = type == ToolType.PIPETTE ? 12 : 6;
      }
      case STROKE -> {
        if (type.anyColour()) {
          this.multiStroke(range, splash, damage, dry);
          this.kick = 5;
          return;
        }
        this.shoot(this.aim, range, splash, damage, dry, false, true);
        this.kick = 6;
      }
      case FAN -> {
        for (int i = -1; i <= 1; i++) {
          this.shoot(this.aim + i * type.spread() * width, range, splash, damage, dry, false, true);
        }
        this.kick = 6;
      }
      case RING -> {
        // flung all around, the wheel turning a little each time
        for (int i = 0; i < 8; i++) {
          double a = this.aim + i * 45 + this.arena.random().nextDouble() * 20;
          this.shoot(a, range * (0.6 + 0.4 * this.arena.random().nextDouble()), splash, damage, dry, false, false);
        }
        this.kick = 4;
      }
      case SCATTER -> {
        // drips flung all around the aim, near and far
        for (int i = 0; i < 5; i++) {
          double a = this.aim + (this.arena.random().nextDouble() * 2 - 1) * 35 * width;
          this.shoot(a, range * (0.35 + 0.65 * this.arena.random().nextDouble()), splash, damage, dry, false, false);
        }
        this.kick = 8;
      }
      case TRAIL -> {}
    }
  }

  private void shoot(double angle, double distance, double splash, double damage, double dry, boolean lob,
      boolean trail) {
    this.shoot(this.colour(), 0, angle, distance, splash, damage, dry, lob, trail);
  }

  /** The colour it paints: the one picked, or with every colour at once its share of the wave's. */
  private Paint colour() {
    return this.arena.getRun().colourFor(this.slot, this.arena.picked());
  }

  /** A shot in a colour, starting {@code side} pixels to the left of the tip (seen along the aim). */
  private void shoot(Paint colour, double side, double angle, double distance, double splash, double damage, double dry,
      boolean lob, boolean trail) {
    double a = Math.toRadians(angle + 90);
    double x = this.tipX() + Math.cos(a) * side, y = this.tipY() + Math.sin(a) * side;
    this.launch(colour, x, y, angle, distance, splash, damage, dry, lob, trail);
    if (this.arena.effects.mirrored()) {
      var twin = WaveEffects.reflect(x, y, angle, splash, damage);
      this.launch(colour, twin.x(), twin.y(), twin.angle(), distance, twin.radius(), twin.damage(), dry, lob, trail);
    }
  }

  private void launch(Paint colour, double x, double y, double angle, double distance, double splash,
      double damage, double dry, boolean lob, boolean trail) {
    Shot shot = new Shot(this.arena, colour, this.tool.type().technique, x, y, angle, distance,
        this.tool.type().speed, splash, damage, dry, lob, trail);
    if (this.tool.type().pierces()) {
      shot.pierce();
    }
    this.arena.add(shot);
  }

  /**
   * The four-colour pen: with a colour picked, a thin line in it; with every colour, a thick line of
   * the wave's colours side by side.
   */
  private void multiStroke(double range, double splash, double damage, double dry) {
    Paint picked = this.arena.picked();
    if (picked != null) {
      this.shoot(picked, 0, this.aim, range, splash * 0.75, damage, dry, false, true);
      return;
    }
    List<Paint> colours = this.arena.getRun().waveColours();
    double gap = splash * 0.9; // touching: one thick line
    int n = colours.size();
    for (int i = 0; i < n; i++) {
      // the lines share the damage of one thick stroke
      this.shoot(colours.get(i), (i - (n - 1) / 2.0) * gap, this.aim, range * 0.85, splash, damage * 1.6 / n, dry,
          false, true);
    }
  }
}
