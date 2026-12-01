package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.HelloApplication;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.Database.DatabaseConnect;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.Node;

import java.sql.Connection;
import java.sql.PreparedStatement;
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
        if(username!=null && passW!=null){
            System.out.println(username + " , " + passW);
            if(!DatabaseConnect.usernameExists(username)){
                if(username.length()>3) {
                    if (passW.length() > 7) {
                        String sql = """
                                INSERT INTO dbo.player
                                (username, passW)
                                VALUES (?, ?)
                                """;
                        try (Connection conn = DatabaseConnect.connect();
                             PreparedStatement stmt = conn.prepareStatement(sql)) {

                            stmt.setString(1, username);
                            stmt.setString(2, passW);

                            stmt.executeUpdate();

                            System.out.println("Player successfully created!");

                            HelloApplication.username=userR.getText();
                            SceneSwitcher.switchTo((Node) event.getSource(), "hello-view.fxml", "Hello!");

                        } catch (SQLException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }else{
                System.out.println("Username or password does fit requirements");
            }
        }else{
            System.out.println("Username or password is blank");
        }
    }
}
