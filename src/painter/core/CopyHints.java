package painter.core;

/** Brief, non-overlapping suggestions based on the live copy. Time is wave time, in seconds. */
public final class CopyHints {
  private double next = 9, until;
  private String message = "";
  private boolean explainedWhite;

  public String update(double now, Template.Progress progress, double target, Paint picked) {
    boolean whitening = picked == Paint.WHITE;
    if (progress.score() >= target || whitening || now >= until) {
      this.message = "";
    }
    if (now < this.next || progress.score() >= target || whitening) {
      return this.message;
    }
    Paint weakest = progress.weakest();
    if (progress.wrong() >= 60 && !this.explainedWhite) {
      this.message = Lang.t("hint.erase");
      this.explainedWhite = true;
    } else if (progress.clean() < 0.80) {
      this.message = Lang.t("hint.clean");
    } else if (weakest != null && weakest != picked && picked != null
        && progress.colours().getOrDefault(picked, 0.0) - progress.colours().get(weakest) >= 0.15) {
      this.message = Lang.t("hint.colour", weakest.label());
    }
    if (!this.message.isEmpty()) {
      this.until = now + 3;
      this.next = now + 18;
    }
    return this.message;
  }
}
