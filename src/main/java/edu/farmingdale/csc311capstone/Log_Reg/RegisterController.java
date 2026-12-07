package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.Node;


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
    private void attempt() {
        LegacyAuth.submit(userR, pass, sub, log, true);
    }
}
