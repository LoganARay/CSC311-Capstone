package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;



public class LoginController {
    @FXML
    private TextField user;

    @FXML
    private TextField pass;

    @FXML
    private Button reg;

    @FXML
    private Button sub;

    @FXML
    private void goReg(ActionEvent event) {
        SceneSwitcher.switchTo((Node) event.getSource(), "register.fxml", "Register");
    }

    @FXML
    private void attempt() {
        LegacyAuth.submit(user, pass, sub, reg, false);
    }
}
