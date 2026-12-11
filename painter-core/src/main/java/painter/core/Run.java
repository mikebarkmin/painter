package painter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One run: the wave reached, money, health, the tools and items carried, and the shop. */
public final class Run {

  public static final int MAX_TOOLS = 6;

  private final long seed;
  private final Random rnd;
  private final List<Tool> tools = new ArrayList<>();
  private final List<ItemType> items = new ArrayList<>();
  private final Shop shop = new Shop();
  private final CharacterType character;
  private int wave = 1;
  private int money;
  private double health;
  private Stats stats;
  private WaveSpec current;

  public Run(long seed, Paint startColor) {
    this(seed, CharacterType.DABBLER, startColor);
  }

  public Run(long seed, CharacterType character, Paint startColor) {
    this.seed = seed;
    this.rnd = new Random(seed);
    this.character = character;
    this.tools.add(new Tool(character.startTool, startColor, 1));
    if (character.secondTool != null) {
      this.tools.add(new Tool(character.secondTool, startColor, 1));
    }
    if (character.onlyOneColour()) {
      this.shop.sellOnly(startColor);
    }
    this.recompute();
    this.health = this.stats.maxHealth;
    this.current = WavePlan.wave(1, this.rnd);
  }

  public CharacterType character() {
    return this.character;
  }

  public long seed() {
    return this.seed;
  }

  public Random random() {
    return this.rnd;
  }

  public int wave() {
    return this.wave;
  }

  public WaveSpec currentWave() {
    return this.current;
  }

  public boolean isWon() {
    return this.wave > WavePlan.WAVES;
  }

  public int money() {
    return this.money;
  }

  public void earn(int amount) {
    this.money += amount;
  }

  public boolean spend(int amount) {
    if (amount > this.money) {
      return false;
    }
    this.money -= amount;
    return true;
  }

  public double health() {
    return this.health;
  }

  public void setHealth(double health) {
    this.health = Math.max(0, Math.min(this.stats.maxHealth, health));
  }

  public Stats stats() {
    return this.stats;
  }

  public List<Tool> tools() {
    return List.copyOf(this.tools);
  }

  public List<ItemType> items() {
    return List.copyOf(this.items);
  }

  public Shop shop() {
    return this.shop;
  }

  /** Whether {@code tool} fits: a free slot, or a twin to merge with. */
  public boolean canTake(Tool tool) {
    return this.tools.size() < MAX_TOOLS || this.tools.stream().anyMatch(t -> t.canMergeWith(tool));
  }

  /** Adds a tool, merging it with an equal one into the next tier when there is one. */
  public void addTool(Tool tool) {
    for (int i = 0; i < this.tools.size(); i++) {
      if (this.tools.get(i).canMergeWith(tool)) {
        this.tools.set(i, tool.next());
        return;
      }
    }
    if (this.tools.size() >= MAX_TOOLS) {
      throw new IllegalStateException("no room for " + tool);
    }
    this.tools.add(tool);
  }

  /** Sells a tool for half its price. */
  public void sellTool(int index) {
    Tool tool = this.tools.remove(index);
    this.money += Shop.scaled(tool.price(), this.wave) / 2;
  }

  public void addItem(ItemType item) {
    double before = this.stats.maxHealth;
    this.items.add(item);
    this.recompute();
    this.setHealth(this.health + Math.max(0, this.stats.maxHealth - before));
  }

  /** Extra strength from carrying several tools of one colour: 2, 4 and 6 tools. */
  public double colorBonus(Paint primary) {
    long n = this.tools.stream().filter(t -> t.color() == primary).count();
    double bonus = n >= 6 ? 0.4 : n >= 4 ? 0.25 : n >= 2 ? 0.1 : 0;
    return this.character.onlyOneColour() ? 2 * bonus : bonus;
  }

  /** The colour most of the tools carry, for the painter's footprints. */
  public Paint mainColor() {
    Paint best = this.tools.get(0).color();
    long bestCount = 0;
    for (Paint p : Paint.PRIMARIES) {
      long n = this.tools.stream().filter(t -> t.color() == p).count();
      if (n > bestCount) {
        best = p;
        bestCount = n;
      }
    }
    return best;
  }

  private void recompute() {
    Stats s = new Stats();
    this.character.apply(s);
    for (ItemType item : this.items) {
      item.apply(s);
    }
    s.maxHealth = Math.max(1, s.maxHealth);
    this.stats = s;
  }

  /** Ends the current wave: pays the reward, heals a little, moves on and stocks the shop. */
  public int finishWave(WaveResult result) {
    int reward = result.reward();
    this.money += reward;
    this.wave++;
    this.setHealth(this.health + this.stats.maxHealth * 0.25);
    if (!this.isWon()) {
      this.current = WavePlan.wave(this.wave, this.rnd);
      this.shop.restock(this.wave, this.rnd);
    }
    return reward;
  }
}
