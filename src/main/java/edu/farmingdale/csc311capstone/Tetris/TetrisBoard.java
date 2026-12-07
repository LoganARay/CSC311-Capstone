package edu.farmingdale.csc311capstone.Tetris;


import edu.farmingdale.csc311capstone.Database.DatabaseConnect;
import edu.farmingdale.csc311capstone.Database.LeaderBoardEntry;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.scene.layout.VBox;
import java.sql.SQLException;
import java.util.ArrayList;

public class TetrisBoard {
    @FXML
    public TableView<LeaderBoardEntry> main;
    @FXML
    public TableView<LeaderBoardEntry> marathon;
    @FXML
    public TableView<LeaderBoardEntry> blitz;
    @FXML
    private Label endless;
    @FXML
    private Label mara;
    @FXML
    private Label bli;

    private String sql0="""
            SELECT username, tetris_h
            FROM dbo.player
            ORDER BY  tetris_h Desc
            """;
    private String sql1="""
            SELECT username, tetris_h6
            FROM dbo.player
            ORDER BY  tetris_h6 Desc
            """;
    private String sql2="""
            SELECT username, tetris_hl
            FROM dbo.player
            ORDER BY  tetris_hl Asc
            """;


    @FXML
    public void initialize() throws SQLException {
        String[] sql= {sql2, sql1, sql0};
        endless.setTranslateX(190);
        endless.setTranslateY(80);
        mara.setTranslateX(520);
        mara.setTranslateY(80);
        bli.setTranslateX(890);
        bli.setTranslateY(80);
        for(int i=2; i>=0; i--) {
            ArrayList<LeaderBoardEntry> playersResults =
                    DatabaseConnect.retriveLeaderBoard(sql[i]);
            TableColumn<LeaderBoardEntry, Number> rank =
                    new TableColumn<>("Rank");
            TableColumn<LeaderBoardEntry, String> username =
                    new TableColumn<>("Username");
            TableColumn<LeaderBoardEntry, Number> score =
                    new TableColumn<>("Score");

            username.setCellValueFactory(data ->
                    new SimpleStringProperty(data.getValue().username()));
            score.setCellValueFactory(data ->
                    new SimpleIntegerProperty(data.getValue().score()));
            rank.setPrefWidth(50);
            username.setPrefWidth(150);
            score.setPrefWidth(100);
            rank.setSortable(false);
            username.setSortable(false);
            score.setSortable(false);
            if(i==2) {
                rank.setCellValueFactory(data ->
                        new SimpleIntegerProperty(
                                main.getItems().indexOf(data.getValue()) + 1));
                main.getColumns().setAll(rank, username, score);
                main.getItems().setAll(playersResults);
                main.setTranslateX(100);
                main.setTranslateY(150);
            }
            else if(i==1){
                rank.setCellValueFactory(data ->
                        new SimpleIntegerProperty(
                                marathon.getItems().indexOf(data.getValue()) + 1));
                marathon.getColumns().setAll(rank, username, score);
                marathon.getItems().setAll(playersResults);
                marathon.setTranslateX(450);
                marathon.setTranslateY(150);
            }
            else{
                rank.setCellValueFactory(data ->
                        new SimpleIntegerProperty(
                                blitz.getItems().indexOf(data.getValue()) + 1));
                blitz.getColumns().setAll(rank, username, score);
                blitz.getItems().setAll(playersResults);
                blitz.setTranslateX(800);
                blitz.setTranslateY(150);
            }
        }
    }

    public void backHome(ActionEvent actionEvent) {
        SceneSwitcher.switchTo((Node) actionEvent.getSource(), "tetris-home.fxml", "Tetris");
    }
}
