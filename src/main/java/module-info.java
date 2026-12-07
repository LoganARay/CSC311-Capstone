module edu.farmingdale.csc311capstone {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires java.net.http;
    requires com.fasterxml.jackson.databind;
    requires jdk.httpserver;
    requires java.desktop;
    requires java.prefs;
    requires java.management;


    opens edu.farmingdale.csc311capstone to javafx.fxml;
    opens edu.farmingdale.csc311capstone.dashboard to javafx.fxml;
    exports edu.farmingdale.csc311capstone.dashboard;
    opens edu.farmingdale.csc311capstone.Pacman to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Pong to javafx.fxml;
    opens edu.farmingdale.csc311capstone.BlackJack to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Snake to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Breakout to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Bomberman to javafx.fxml;
    opens edu.farmingdale.csc311capstone.SpaceInvaders to javafx.fxml;
    opens edu.farmingdale.csc311capstone.MoleMiner to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Tetris to javafx.fxml;
    opens edu.farmingdale.csc311capstone.Log_Reg to javafx.fxml;
    exports edu.farmingdale.csc311capstone;
    exports edu.farmingdale.csc311capstone.Database;
    opens edu.farmingdale.csc311capstone.Database to com.fasterxml.jackson.databind;
    exports edu.farmingdale.csc311capstone.Tetris;
}