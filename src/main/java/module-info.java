module ch.zhaw.zh.budget.pm3fs26it24ta_winteam5 {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.bootstrapfx.core;
    requires java.logging;
    requires org.apache.pdfbox;

    // Main package (BudgetApplication)
    opens ch.zhaw.zh.budget.pm3fs26it24ta_winteam5 to javafx.fxml;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5;

    // Controller package must be opened for FXML (reflection)
    opens ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller to javafx.fxml;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.controller;

    // Export model and service
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util;
    exports ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.di;
}