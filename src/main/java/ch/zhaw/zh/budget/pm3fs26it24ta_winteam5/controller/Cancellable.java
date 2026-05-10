package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

/**
 * Implemented by form controllers that need a "back to home" action on cancel.
 * MainController injects the callback after loading the view.
 */
public interface Cancellable {

    /**
     * Registers the callback to invoke when the user cancels the current form.
     *
     * @param onCancel runnable called by the "cancel" / "back" button; must not be {@code null}
     */
    void setOnCancel(Runnable onCancel);
}
