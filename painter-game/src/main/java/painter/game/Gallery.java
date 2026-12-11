package painter.game;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.openpatch.scratch.save.SaveData;

/**
 * Every painting ever finished, kept between runs: the pictures as PNG files beside the save file,
 * their titles and plaques in it.
 */
public final class Gallery {

  /** One painting on the wall. Public fields: SaveData writes them as JSON. */
  public static class Painting {
    public String title = "";
    public String file = "";
    public int run;
    public int wave;
    /** Coverage, or the copy's accuracy for a master study, 0 to 1. */
    public double score;
    public double target;
    public String frame = "wood";
    /** The masterpiece copied on a boss wave, or "" for an ordinary wave. */
    public String master = "";
    public long time;
  }

  /** The save file's content. */
  public static class Data {
    public int runs;
    public Painting[] paintings = new Painting[0];
  }

  private final SaveData<Data> saves;
  private final Data data;

  private Gallery(SaveData<Data> saves, Data data) {
    this.saves = saves;
    this.data = data;
  }

  public static Gallery load() {
    SaveData<Data> saves = new SaveData<>("painter.game", "gallery", Data.class);
    Data data;
    try {
      data = saves.loadOrDefault(Data::new);
    } catch (IOException e) {
      System.err.println("The gallery could not be read, starting an empty one: " + e.getMessage());
      data = new Data();
    }
    return new Gallery(saves, data);
  }

  /** The folder the paintings' pictures are kept in. */
  public Path folder() {
    return this.saves.path().getParent().resolve("paintings");
  }

  /** Counts a new run and returns its number. */
  public int startRun() {
    this.data.runs++;
    this.save();
    return this.data.runs;
  }

  public int runs() {
    return this.data.runs;
  }

  /** Newest first. */
  public List<Painting> paintings() {
    List<Painting> list = new ArrayList<>(Arrays.asList(this.data.paintings));
    list.sort((a, b) -> Long.compare(b.time, a.time));
    return list;
  }

  public List<Painting> paintingsOfRun(int run) {
    return this.paintings().stream().filter(p -> p.run == run).sorted((a, b) -> a.wave - b.wave).toList();
  }

  public int count() {
    return this.data.paintings.length;
  }

  public void add(Painting painting) {
    Painting[] more = Arrays.copyOf(this.data.paintings, this.data.paintings.length + 1);
    more[more.length - 1] = painting;
    this.data.paintings = more;
    this.save();
  }

  private void save() {
    try {
      Files.createDirectories(this.folder());
      this.saves.save(this.data);
    } catch (IOException e) {
      System.err.println("The gallery could not be saved: " + e.getMessage());
    }
  }
}
