package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.HelloApplication;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.Database.DatabaseConnect;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

import java.sql.SQLException;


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
    private void initialize(){

    }


    @FXML
    private void goReg(ActionEvent event) {
        SceneSwitcher.switchTo((Node) event.getSource(), "register.fxml", "Register");
    }

    @FXML
    private void attempt(ActionEvent event) throws SQLException {
        if(DatabaseConnect.login(user.getText(),pass.getText())){
            HelloApplication.username=user.getText();
            SceneSwitcher.switchTo((Node) event.getSource(), "hello-view.fxml", "Hello!");
        }
    }
}
