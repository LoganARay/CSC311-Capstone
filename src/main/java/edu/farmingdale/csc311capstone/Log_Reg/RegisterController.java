package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.Database.DatabaseConnect;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.Node;

import java.sql.SQLException;

public class RegisterController {
    @FXML
    private TextField userR;

    @FXML
    private TextField pass;

    @FXML
    private Button log;

    @FXML
    private Button sub;

    @FXML
    private void goLog(ActionEvent event) {
        SceneSwitcher.switchTo((Node) event.getSource(), "login.fxml", "Login");
    }

    @FXML
    private void attempt(ActionEvent event) throws SQLException {
        String username = userR.getText();
        String passW = pass.getText();
        if (username == null || passW == null
                || username.length() < 4 || username.length() > 20
                || passW.length() < 8 || passW.length() > 20) return;
        if (DatabaseConnect.register(username, passW)) {
            SceneSwitcher.showSignedInMenu((Node) event.getSource(), username);
        }
    }
}
