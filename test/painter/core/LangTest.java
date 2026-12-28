package painter.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Every text exists in every language, with the same blanks to fill. */
class LangTest {

  /** A format blank; no text uses the space flag, so "40% stronger" is not one. */
  private static final Pattern BLANK = Pattern.compile("%(\\d+\\$)?[-#+0,(]*\\d*(\\.\\d+)?([a-zA-Z%])");

  @AfterEach
  void english() {
    Lang.use("en");
  }

  private static Properties bundle(String suffix) throws IOException {
    Properties p = new Properties();
    try (InputStream in = Lang.class.getResourceAsStream("/painter/lang/painter" + suffix + ".properties")) {
      p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
    }
    return p;
  }

  /** The kinds of blanks, sorted by the argument they take: "1d 2s". */
  private static List<String> blanks(String text) {
    List<String> found = new ArrayList<>();
    Matcher m = BLANK.matcher(text);
    int next = 1;
    while (m.find()) {
      if (m.group(3).equals("%")) {
        continue;
      }
      int index = m.group(1) != null ? Integer.parseInt(m.group(1).replace("$", "")) : next++;
      found.add(index + m.group(3));
    }
    found.sort(null);
    return found;
  }

  @Test
  void germanHasEveryTextWithTheSameBlanks() throws IOException {
    Properties en = bundle(""), de = bundle("_de");
    assertEquals(en.keySet(), de.keySet(), "the same keys");
    for (Object key : en.keySet()) {
      String k = (String) key;
      assertEquals(blanks(en.getProperty(k)), blanks(de.getProperty(k)), k);
      assertEquals(en.getProperty(k).split("\\|").length, de.getProperty(k).split("\\|").length, k + ": list length");
    }
  }

  @Test
  void everyThingHasItsTexts() {
    for (String language : Lang.LANGUAGES) {
      Lang.use(language);
      List<String> shown = new ArrayList<>();
      for (ItemType i : ItemType.values()) {
        shown.add(i.label());
        shown.add(i.description());
      }
      for (ToolType t : ToolType.values()) {
        shown.add(t.label());
        shown.add(t.description());
      }
      for (CharacterType c : CharacterType.values()) {
        shown.add(c.label());
        shown.add(c.tagline());
        shown.addAll(c.perks());
        c.base().forEach(m -> shown.add(m.describe()));
      }
      for (Curator c : Curator.values()) {
        shown.add(c.label());
        shown.add(c.role());
        shown.add(c.quote());
        shown.add(c.describe());
      }
      for (Achievement a : Achievement.values()) {
        shown.add(a.label());
        shown.add(a.text());
      }
      for (EnemyType e : EnemyType.values()) {
        shown.add(e.label());
      }
      for (Paint p : Paint.values()) {
        shown.add(p.label());
        shown.add(p.inline());
        shown.add(Titles.adjective(p));
      }
      for (FrameTier f : FrameTier.values()) {
        shown.add(f.label());
      }
      for (Rarity r : Rarity.values()) {
        shown.add(Lang.t("rarity." + r.name().toLowerCase()));
      }
      for (EnemyType boss : EnemyType.values()) {
        if (boss.role != EnemyType.Role.BOSS) {
          continue;
        }
        shown.add(WavePlan.template(boss).name());
        shown.add(Lang.t("boss.text." + boss.id()));
      }
      for (Stat st : Stat.values()) {
        shown.add(st.label());
        shown.add(st.describe(0.1));
      }
      assertEquals(Titles.NOUNS, Lang.list("title.nouns").length, language + ": title nouns");
      for (String s : shown) {
        // a missing text shows its key, which has dots and no spaces
        assertFalse(s.matches("[a-z_]+(\\.[a-z_]+)+"), language + ": no text for " + s);
      }
    }
  }

  @Test
  void toolsAreNamedByKindAndTier() {
    Tool tool = new Tool(ToolType.SPRAY, 2);
    Lang.use("en");
    assertEquals("Spray Can II", tool.label());
    Lang.use("de");
    assertEquals("Sprühdose II", tool.label());
    assertEquals("Kopiere „Komposition in Grundfarben“: jedes Feld in seiner Farbe, die weißen bleiben frei",
        Lang.t("hud.copy", Template.gridMaster().name()));
  }

  @Test
  void titlesPickTheSameNounInEveryLanguage() {
    Lang.use("en");
    String en = Titles.title(3, Paint.BLUE, new Random(7));
    Lang.use("de");
    String de = Titles.title(3, Paint.BLUE, new Random(7));
    assertTrue(en.startsWith("Untitled No. 3 - Cobalt "), en);
    assertTrue(de.startsWith("Ohne Titel Nr. 3 - ") && de.endsWith(" in Kobalt"), de);
    assertNotEquals(en, de);
  }

  @Test
  void numbersIgnoreTheMachinesLocale() {
    Lang.use("de");
    String stats = Lang.t("shop.stats", 10, 20, 100, 1.5);
    assertTrue(stats.contains("x1.50"), stats);
  }
}
