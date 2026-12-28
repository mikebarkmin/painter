package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CopyHintsTest {
  private static final Template.Progress BEHIND = new Template.Progress(
      0.4, 1, Map.of(Paint.RED, 0.6, Paint.BLUE, 0.1, Paint.YELLOW, 0.4), 0);
  private static final Template.Progress SPILL = new Template.Progress(
      0.3, 0.6, Map.of(Paint.RED, 0.2), 80);

  @Test
  void underlineOnlyWhenOneVisiblePercentageIsLowest() {
    assertEquals(Paint.BLUE, BEHIND.weakest());
    assertNull(SPILL.weakest());
    assertNull(new Template.Progress(0.35, 1, Map.of(Paint.RED, 0.4, Paint.BLUE, 0.401), 0).weakest());
  }

  @Test
  void aHintExpiresAndDoesNotStackOrRepeatDuringCooldown() {
    var hints = new CopyHints();
    assertEquals("", hints.update(0, SPILL, 0.5, Paint.RED));
    assertEquals(Lang.t("hint.erase"), hints.update(9, SPILL, 0.5, Paint.RED));
    assertEquals(Lang.t("hint.erase"), hints.update(10, BEHIND, 0.5, Paint.RED));
    assertEquals("", hints.update(12, SPILL, 0.5, Paint.RED));
    assertEquals("", hints.update(26, SPILL, 0.5, Paint.RED));
    assertEquals(Lang.t("hint.clean"), hints.update(27, SPILL, 0.5, Paint.RED));
    assertEquals("", hints.update(28, SPILL, 0.5, Paint.WHITE));
  }

  @Test
  void noColourReminderForAnActiveColourOrWhenTheTargetIsMet() {
    var hints = new CopyHints();
    assertEquals("", hints.update(12, BEHIND, 0.5, Paint.BLUE));
    assertEquals("", hints.update(13, BEHIND, 0.5, null));
    assertEquals(Lang.t("hint.colour", Paint.BLUE.label()), hints.update(14, BEHIND, 0.5, Paint.RED));
    assertEquals("", hints.update(15, BEHIND, 0.4, Paint.RED));
  }

  @Test
  void errorsExcludeMissingPaintAndRespectMixes() {
    var template = new Template("test", List.of(new Template.Area(0, 0, 0.5, 1, Template.Want.RED)));
    var grid = new PaintGrid(4, 1, 10);
    assertEquals(0, template.progress(grid).wrong());
    grid.paint(0, 0, 30, Paint.BLUE, 2);
    grid.paint(-15, 0, 3, Paint.RED, 2);
    grid.clean(15, 0, 3, true, 0, () -> 1);
    assertEquals(2, template.progress(grid).wrong());
    assertEquals(0.5, template.progress(grid).clean());
  }
}
