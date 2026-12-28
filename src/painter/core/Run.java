package painter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One run: the wave reached, money, health, the tools and items carried, and the shop. It tells the
 * shop which offers suit what it carries ({@link Shop.Fit}), for luck to favour.
 */
public final class Run implements Shop.Fit {

  public static final int MAX_TOOLS = 6;
  public static final int MAX_LEGENDARIES = 2;

  private final long seed;
  private final Random rnd;
  private final List<Tool> tools = new ArrayList<>();
  private final List<ItemType> items = new ArrayList<>();
  private final Shop shop = new Shop();
  private final CharacterType character;
  private int wave = 1;
  /** Goes on past the last wave, wave after wave, until one is lost. */
  private boolean endless;
  private int money;
  private double health;
  private Stats stats;
  private WaveSpec current;
  /** The seed the current wave's random parts (its colours, its boss) come from, so a saved run gets it back. */
  private long waveSeed;
  /** Who judges the paintings: the difficulty. */
  private final Curator curator;
  /** The colours the run paints in: they only look different. */
  private final Palette palette;
  /** The one colour a one-colour painter paints every wave in, or null. */
  private final Paint onlyColour;

  public Run(long seed, Paint onlyColour) {
    this(seed, CharacterType.DABBLER, onlyColour);
  }

  public Run(long seed, CharacterType character, Paint onlyColour) {
    this(seed, character, onlyColour, Curator.JUNIOR);
  }

  public Run(long seed, CharacterType character, Paint onlyColour, Curator curator) {
    this(seed, character, onlyColour, curator, Palette.MATISSE);
  }

  /**
   * A new run.
   *
   * @param onlyColour the colour a one-colour painter (the Purist) paints in; others ignore it
   */
  public Run(long seed, CharacterType character, Paint onlyColour, Curator curator, Palette palette) {
    this.seed = seed;
    this.curator = curator;
    this.palette = palette;
    this.rnd = new Random(seed);
    this.character = character;
    this.tools.add(new Tool(character.startTool, 1));
    if (character.secondTool != null) {
      this.tools.add(new Tool(character.secondTool, 1));
    }
    this.onlyColour = character.onlyOneColour() ? onlyColour : null;
    if (this.onlyColour != null) {
      this.shop.sellOnly(onlyColour);
    }
    this.recompute();
    this.shop.fitTo(this);
    this.health = this.stats.maxHealth;
    this.nextWave();
  }

  /** A run continued from a save. */
  private Run(Saved s) {
    this.seed = s.seed;
    this.rnd = new Random(s.random);
    this.character = CharacterType.valueOf(s.character.toUpperCase());
    this.curator = s.curator.isEmpty() ? Curator.JUNIOR : Curator.valueOf(s.curator.toUpperCase());
    this.palette = s.palette.isEmpty() ? Palette.ofSeed(s.seed) : Palette.valueOf(s.palette.toUpperCase());
    Paint only = s.onlyColour.isEmpty() ? null : Paint.valueOf(s.onlyColour.toUpperCase());
    this.onlyColour = this.character.onlyOneColour() ? (only == null ? Paint.RED : only) : null;
    for (String t : s.tools) {
      this.tools.add(Saved.tool(t));
    }
    this.shop.restore(s);
    for (String i : s.items) {
      ItemType item = ItemType.valueOf(i.toUpperCase());
      if (this.shop.canOwn(item)) {
        this.items.add(item);
        this.shop.own(item);
      }
    }
    this.wave = s.wave;
    this.endless = s.endless;
    this.money = s.money;
    this.recompute();
    this.shop.fitTo(this);
    this.health = Math.max(1, Math.min(this.stats.maxHealth, s.health));
    this.waveSeed = s.waveSeed;
    this.current = this.planWave();
  }

  /**
   * A run as plain values, to keep it between games: its public fields can be written as JSON.
   * Tools are written as "spray 2" (older saves: "spray red 2"), items by their id, shop offers as "tool spray 1 26",
   * "item beret 14" or "" for a slot sold out.
   */
  public static final class Saved {
    public long seed;
    public String character = "";
    /** The curator's id; empty in saves from before curators: the first. */
    public String curator = "";
    /** The palette's id; empty in saves from before palettes were chosen: it follows from the seed. */
    public String palette = "";
    public int wave;
    /** Painting on past the last wave; false in older saves. */
    public boolean endless;
    public int money;
    /** From before white paint replaced the eraser: read, never used. */
    public int eraserTier = 1;
    public double health;
    public String[] tools = new String[0];
    public String[] items = new String[0];
    public String[] offers = new String[0];
    public boolean[] locked = new boolean[0];
    public int rerolls;
    public String onlyColour = "";
    /** Where the run's random numbers go on from. */
    public long random;
    public long waveSeed;

    static String tool(Tool t) {
      return t.type().id() + " " + t.tier();
    }

    /** A tool from "spray 2", or from an older save's "spray red 2" (the colour is gone). */
    static Tool tool(String s) {
      String[] w = s.split(" ");
      return new Tool(ToolType.valueOf(w[0].toUpperCase()), Integer.parseInt(w[w.length - 1]));
    }
  }

  /**
   * The run as it is now, to be saved. Its random numbers start again from a seed drawn here and
   * written into the save, so the run goes on the same whether it is continued or not.
   */
  public Saved save() {
    Saved s = new Saved();
    s.seed = this.seed;
    s.character = this.character.id;
    s.curator = this.curator.id();
    s.palette = this.palette.id();
    s.wave = this.wave;
    s.endless = this.endless;
    s.money = this.money;
    s.health = this.health;
    s.tools = this.tools.stream().map(Saved::tool).toArray(String[]::new);
    s.items = this.items.stream().map(ItemType::id).toArray(String[]::new);
    this.shop.save(s);
    s.random = this.rnd.nextLong();
    this.rnd.setSeed(s.random);
    s.waveSeed = this.waveSeed;
    return s;
  }

  /** Continues a saved run. */
  public static Run restore(Saved saved) {
    return new Run(saved);
  }

  /** The wave to play next, its random parts from a seed of their own. */
  private void nextWave() {
    this.waveSeed = this.stream("wave", this.wave).nextLong();
    this.current = this.planWave();
  }

  /**
   * Random numbers for one purpose at one place in the run, from the run's seed alone: the same
   * seed gives the same waves and shops, whatever happened before (a reroll more, a screen
   * opened twice).
   */
  public Random stream(String purpose, int... places) {
    long h = SeedCode.mix(this.seed ^ purpose.hashCode() * 0x9e3779b97f4a7c15L);
    for (int place : places) {
      h = SeedCode.mix(h + place * 0x632be59bd9b4e019L);
    }
    return new Random(h);
  }

  /** The client's job for the wave to play, or null on a boss wave. Follows from the seed. */
  public Commission commission() {
    if (this.current.isBoss()) {
      return null;
    }
    return Commission.plan(this.wave, this.current.colours(), this.current.target(),
        this.stream("commission", this.wave));
  }

  private WaveSpec planWave() {
    WaveSpec spec = WavePlan.wave(this.wave, new Random(this.waveSeed), this.curator, this.onlyColour);
    return this.items.contains(ItemType.GOLDEN_HOURGLASS) ? spec.withHourglass() : spec;
  }

  /** A tool kind suits the painter: 2 for one carried (two equal tools merge), 1 for a technique used. */
  @Override
  public double of(ToolType type) {
    double fit = type == this.stats.favourite ? 1 : 0;
    for (Tool t : this.tools) {
      if (t.type() == type) {
        return t.tier() < Tool.MAX_TIER ? 2 : 1;
      }
      if (t.type().technique == type.technique) {
        fit = 1;
      }
    }
    return fit;
  }

  /** An item suits the painter by what it does for the tools carried, on average: -1 to 2. */
  @Override
  public double of(ItemType item) {
    if (this.tools.isEmpty()) {
      return 0;
    }
    Stats with = this.statsWith(item);
    double sum = 0;
    for (Tool t : this.tools) {
      Tool.Change c = t.change(this.stats, with);
      sum += (c.damage() + c.paint()) / 2 + c.range() / 4;
    }
    return Math.max(-1, Math.min(2, sum / this.tools.size() * 5));
  }

  public Curator curator() {
    return this.curator;
  }

  public Palette palette() {
    return this.palette;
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

  /** Whether the last wave was passed. An endless run stays won, however it ends. */
  public boolean isWon() {
    return this.wave > WavePlan.WAVES;
  }

  /** Whether the run goes on past the last wave, wave after wave, until one is lost. */
  public boolean isEndless() {
    return this.endless;
  }

  /** Whether there is no next wave: the last was passed and the run does not go on. */
  public boolean isFinished() {
    return this.isWon() && !this.endless;
  }

  /**
   * After winning: paint on. The run keeps everything it has and goes on, after the shop, with the
   * next wave, ever harder (see {@link WavePlan}), until a wave is lost.
   */
  public void continueEndless() {
    if (!this.isWon() || this.endless) {
      return;
    }
    this.endless = true;
    this.nextWave();
    this.shop.restock(this.wave, this.stream("shop", this.wave), this.stats.luck);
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

  /**
   * The painter's stress: what the player sees. It is the other side of health: it fills up as
   * the painter is hit, up to the stress resistance ({@link Stats#maxHealth}); full, they are
   * overwhelmed.
   */
  public double stress() {
    return this.stats.maxHealth - this.health;
  }

  /** How much of the stress resistance is used up, 0 (calm) to 1 (overwhelmed). */
  public double stressShare() {
    return this.stress() / this.stats.maxHealth;
  }

  /** A deep breath taken: a third of the stress resistance's worth of stress goes. */
  public void breathe() {
    this.setHealth(this.health + this.stats.maxHealth * BREATH);
  }

  /** How much of the stress resistance a deep breath frees. */
  public static final double BREATH = 1.0 / 3;

  /**
   * The chance that a beaten enemy leaves a deep breath behind: small when calm, three times as
   * big when almost overwhelmed, a little bigger with luck.
   */
  public double breathChance() {
    return Math.min(0.2, 0.025 * (1 + 2 * this.stressShare()) * (1 + Math.max(0, this.stats.luck) * 0.01));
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

  /** Items the shop does not offer: those not unlocked yet. */
  public void lockItems(java.util.Collection<ItemType> items) {
    this.shop.lock(items);
  }

  public Shop shop() {
    return this.shop;
  }

  /** Whether {@code tool} fits: a free slot, or a twin to merge with. */
  public boolean canTake(Tool tool) {
    return this.tools.size() < MAX_TOOLS || this.tools.stream().anyMatch(t -> t.canMergeWith(tool));
  }

  /**
   * Adds a tool, merging it with an equal one into the next tier when there is one, and that one
   * again with an equal one of its tier (I + I gives II, which meets the II already carried: III).
   * The merged tool takes the place of the first tool it merged with.
   */
  public void addTool(Tool tool) {
    Tool t = tool;
    int place = -1;
    for (int i = this.mergeIndex(t); i >= 0; i = this.mergeIndex(t)) {
      this.tools.remove(i);
      place = place < 0 ? i : Math.min(place, i);
      t = t.next();
    }
    if (place >= 0) {
      this.tools.add(place, t);
      return;
    }
    if (this.tools.size() >= MAX_TOOLS) {
      throw new IllegalStateException("no room for " + tool);
    }
    this.tools.add(t);
  }

  private int mergeIndex(Tool tool) {
    for (int i = 0; i < this.tools.size(); i++) {
      if (this.tools.get(i).canMergeWith(tool)) {
        return i;
      }
    }
    return -1;
  }

  /**
   * Swaps two tools. The order is the ring's: the first tool aims at the pointer, the others sit
   * round the ring after it.
   */
  public void swapTools(int a, int b) {
    if (a < 0 || b < 0 || a >= this.tools.size() || b >= this.tools.size()) {
      return;
    }
    java.util.Collections.swap(this.tools, a, b);
  }

  /** Sells a tool for half its price. */
  public void sellTool(int index) {
    Tool tool = this.tools.remove(index);
    this.money += Shop.scaled(tool.price(), this.wave) / 2;
  }

  public int legendaryCount() {
    return (int) this.items.stream().filter(i -> i.rarity == Rarity.LEGENDARY).count();
  }

  public void addItem(ItemType item) {
    if (!this.shop.canOwn(item)) {
      return;
    }
    double before = this.stats.maxHealth;
    this.items.add(item);
    this.shop.own(item);
    if (item == ItemType.GOLDEN_HOURGLASS) {
      this.current = this.current.withHourglass();
    }
    this.recompute();
    this.setHealth(this.health + Math.max(0, this.stats.maxHealth - before));
  }

  /** The colours of the wave to play, in the order red, blue, yellow: the colours the player can pick. */
  public List<Paint> waveColours() {
    return this.current.colours();
  }

  /**
   * The colour the tool in ring place {@code slot} paints: the colour picked, or with every colour
   * at once (none picked) the wave's colours shared out round the ring.
   */
  public Paint colourFor(int slot, Paint picked) {
    List<Paint> colours = this.waveColours();
    return picked != null ? picked : colours.get(Math.floorMod(slot, colours.size()));
  }

  /**
   * The colour the colour keys (E forward, Q back) lead to. They go round the wave's colours and
   * white (every colour at once is the right mouse button's). A colour not in the wave counts as
   * the first one.
   *
   * @param picked the colour picked now
   * @param steps positive turns forward, negative back
   * @return the new colour
   */
  public Paint turnPick(Paint picked, int steps) {
    List<Paint> ring = new ArrayList<>(this.waveColours());
    ring.add(Paint.WHITE); // white, to clear mistakes, comes after the colours
    int i = Math.max(0, ring.indexOf(picked));
    return ring.get(Math.floorMod(i + steps, ring.size()));
  }

  /** The wave's first colour: the HUD's wave badge. */
  public Paint mainColor() {
    return this.waveColours().get(0);
  }

  /** The painter's numbers before any item: the starting point the stats overview compares with. */
  public Stats baseStats() {
    Stats s = new Stats();
    this.character.apply(s);
    return s;
  }

  private void recompute() {
    this.stats = this.statsOf(this.items);
  }

  /** The painter's numbers if they also carried {@code extra}: to see what an item would do. */
  public Stats statsWith(ItemType extra) {
    List<ItemType> more = new ArrayList<>(this.items);
    more.add(extra);
    return this.statsOf(more);
  }

  private Stats statsOf(List<ItemType> items) {
    Stats s = new Stats();
    this.character.apply(s);
    for (ItemType item : items) {
      item.apply(s);
    }
    // early waves keep paint wet longer
    s.dryTime *= WavePlan.wetScale(this.wave);
    // downsides add up, but never to nothing
    s.maxHealth = Math.max(1, s.maxHealth);
    s.speed = Math.max(60, s.speed);
    s.fireRate = Math.max(0.3, s.fireRate);
    s.area = Math.max(0.3, s.area);
    s.range = Math.max(0.4, s.range);
    s.damage = Math.max(0.2, s.damage);
    s.armor = Math.max(0, s.armor);
    s.income = Math.max(0.2, s.income);
    // stubborn paint also holds against the enemies' white: never all of it
    s.cleanResist = Math.min(Stats.MAX_CLEAN_RESIST, s.cleanResist);
    return s;
  }

  /** Ends the current wave: pays the reward, heals a little, moves on and stocks the shop. */
  public int finishWave(WaveResult result) {
    int reward = result.reward();
    this.money += reward;
    this.wave++;
    this.recompute(); // the wet time changes over the early waves
    this.setHealth(this.health + this.stats.maxHealth * 0.25);
    if (!this.isFinished()) {
      this.nextWave();
      this.shop.restock(this.wave, this.stream("shop", this.wave), this.stats.luck);
    }
    return reward;
  }
}
