package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

/**
 * Implemented by form controllers that need a "back to home" action on cancel.
 * MainController injects the callback after loading the view.
 */
public interface Cancellable {
    void setOnCancel(Runnable onCancel);
}
