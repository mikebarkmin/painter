package painter.game.screens;

import painter.core.Lang;
import org.openpatch.scratch.Window;
import painter.game.Art;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** The title: pick the colour of the first spray can and start a run, or visit the gallery. */
public final class TitleStage extends ScreenStage {

  public TitleStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    this.add(new Panel("panel_dark", 0, 112, 620, 184));
    this.add(new Label("PAINTER", 0, 150, 84, Look.GOLD).heading());
    this.add(new Label(Lang.t("title.tagline"), 0, 88, Look.TEXT, Look.CANVAS));
    // the story: three curators to win over
    this.add(new Label(Lang.t("title.story"), 0, 56, 16, Look.GOLD, org.openpatch.scratch.TextAlign.CENTER, 560));

    // a run kept from an earlier game goes on from its shop
    painter.game.SavedRun.Data saved = painter.game.SavedRun.load();
    if (saved != null) {
      this.add(new Button(Lang.t("title.continue", saved.run.wave), 0, -45, 300, 60, "button", () -> {
        painter.game.SavedRun.resume(saved);
        Window.getInstance().transitionToStage(new ShopStage(Session.run), 0.4);
      }));
      this.add(new Button(Lang.t("button.newRun"), 0, -118, 220, 46, "button_blue",
          () -> Window.getInstance().transitionToStage(new CharacterStage(), 0.4)));
    } else {
      this.add(new Button(Lang.t("button.newRun"), 0, -64, 280, 62, "button",
          () -> Window.getInstance().transitionToStage(new CharacterStage(), 0.4)));
    }

    int n = Session.gallery.count();
    this.add(new Button(Lang.t("title.gallery", n), -306, -184, 190, 46, "button_grey",
        () -> Window.getInstance().transitionToStage(new GalleryStage(), 0.4)));
    this.add(new Button(Lang.t("title.collection"), -102, -184, 190, 46, "button_grey",
        () -> Window.getInstance().transitionToStage(new CollectionStage(), 0.4)));
    this.add(new Button(Lang.t("button.settings"), 102, -184, 190, 46, "button_grey",
        () -> Window.getInstance().transitionToStage(new SettingsStage(), 0.4)));
    this.add(new Button(Lang.t("button.quit"), 306, -184, 190, 46, "button_grey", () -> Window.getInstance().exit()));
    this.add(new Panel("card_dark", 0, -234, 802, 42).withSlice(12));
    this.add(new Label(Lang.t("title.help"), 0, -232, 17,
        Look.CANVAS));
  }

}
