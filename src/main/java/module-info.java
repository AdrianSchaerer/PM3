module ch.zhaw.zh.budget.pm3fs26it24ta_winteam5 {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.bootstrapfx.core;

    opens ch.zhaw.zh.budget.pm3fs26it24ta_winteam5 to javafx.fxml;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5;
}