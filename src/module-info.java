module socialnetwork {

    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    exports socialnetwork;

    opens socialnetwork.controller to javafx.fxml;
    opens socialnetwork.domain to javafx.base;
}