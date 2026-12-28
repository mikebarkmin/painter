package painter.game;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.openpatch.scratch.save.SaveData;

/**
 * The paintings, kept between runs: the pictures as PNG files beside the save file, their titles
 * and plaques in it. Every wave's painting is kept until the run is over, for its last screen;
 * only the starred ones hang in the gallery and outlast the run.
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
    /** Starred by the player: hangs in the gallery and stays after the run. */
    public boolean starred;
  }

  /** The save file's content. */
  public static class Data {
    public int runs;
    /** 2 since paintings are starred; before, every painting hung in the gallery. */
    public int version;
    /** Paintings ever made, kept or not: numbers the untitled ones. */
    public int made;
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
    Gallery gallery = new Gallery(saves, data);
    if (data.version < 2) {
      // from before stars: everything hung in the gallery, so it keeps hanging there
      for (Painting p : data.paintings) {
        p.starred = true;
      }
      data.version = 2;
      data.made = Math.max(data.made, data.paintings.length);
      if (data.paintings.length > 0) {
        gallery.save();
      }
    }
    return gallery;
  }

  /** The folder the paintings' pictures are kept in. */
  public Path folder() {
    return this.saves.path().getParent().resolve("paintings");
  }

  /**
   * Counts a new run and returns its number. The paintings of earlier runs that were not starred
   * go, with their pictures: their runs are over.
   */
  public int startRun() {
    this.data.runs++;
    List<Painting> keep = new ArrayList<>();
    for (Painting p : this.data.paintings) {
      if (p.starred) {
        keep.add(p);
      } else if (p.file != null && !p.file.isEmpty()) {
        try {
          Files.deleteIfExists(Path.of(p.file));
        } catch (IOException e) {
          System.err.println("A painting's picture could not be deleted: " + e.getMessage());
        }
      }
    }
    this.data.paintings = keep.toArray(new Painting[0]);
    this.save();
    return this.data.runs;
  }

  public int runs() {
    return this.data.runs;
  }

  /** The paintings hanging in the gallery (the starred ones), newest first. */
  public List<Painting> paintings() {
    List<Painting> list = new ArrayList<>(Arrays.stream(this.data.paintings).filter(p -> p.starred).toList());
    list.sort((a, b) -> Long.compare(b.time, a.time));
    return list;
  }

  /** Every painting of a run, starred or not, first wave first. */
  public List<Painting> paintingsOfRun(int run) {
    return Arrays.stream(this.data.paintings).filter(p -> p.run == run).sorted((a, b) -> a.wave - b.wave).toList();
  }

  /** How many paintings hang in the gallery. */
  public int count() {
    return (int) Arrays.stream(this.data.paintings).filter(p -> p.starred).count();
  }

  /** How many paintings were ever made: numbers the untitled ones. */
  public int made() {
    return this.data.made;
  }

  /** Hangs the painting in the gallery, or takes it down (it stays with its run). */
  public void star(Painting painting, boolean starred) {
    painting.starred = starred;
    this.save();
  }

  public void rename(Painting painting, String title) {
    painting.title = title;
    this.save();
  }

  public void add(Painting painting) {
    Painting[] more = Arrays.copyOf(this.data.paintings, this.data.paintings.length + 1);
    more[more.length - 1] = painting;
    this.data.paintings = more;
    this.data.made++;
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
