package edu.farmingdale.csc311capstone.Tetris;

import edu.farmingdale.csc311capstone.MediaFiles;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;

public class TetrisHomepage {
    @FXML
    private Button leaderboard;
    @FXML
    private Button blitz;
    @FXML
    private Button mainMenu;
    @FXML
    private Button marathon;
    @FXML
    private Button six;
    @FXML
    private AnchorPane root;
    @FXML
    private Button baseTetris;

    private MediaPlayer mainMenuTheme;
    private AudioClip startSound;
    private MediaPlayer soundEffect;

    @FXML
    private void initialize(){
        six.setVisible(false);
        URL resource = getClass().getResource("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/mainMenuTheme.mp3");
        if (resource != null) {
            Media media = MediaFiles.open(resource);
            mainMenuTheme = new MediaPlayer(media);
            mainMenuTheme.setCycleCount(MediaPlayer.INDEFINITE);
            mainMenuTheme.play();
        }

        AudioClip hoverSound = new AudioClip(getClass().getResource("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/menuHover.wav").toExternalForm());

        mainMenu.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });
        marathon.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });
        six.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });
        baseTetris.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });
        blitz.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });
        leaderboard.hoverProperty().addListener((obs, wasHovered, isNowHovered) -> {
            if (isNowHovered) {
                hoverSound.play();
            }
        });

    }
    @FXML
    private void openBaseTetris(ActionEvent event) {

        URL resource = getClass().getResource(
                "/edu/farmingdale/csc311capstone/TetrisSoundsEffects/startGame.wav"
        );

        if(resource != null){
            startSound = new AudioClip(resource.toExternalForm());
            startSound.play();
        } else {
            System.out.println("Sound effect not found!");
        }

        mainMenuTheme.stop();
        switchToTetris((Node) event.getSource(), ArcadeMode.TETRIS_STANDARD);

    }

    public void backHome(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        SceneSwitcher.showMenu(root);
    }

    public void openMarathon(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        URL resource = getClass().getResource(
                "/edu/farmingdale/csc311capstone/TetrisSoundsEffects/startGame.wav"
        );

        if(resource != null){
            startSound = new AudioClip(resource.toExternalForm());
            startSound.play();
        } else {
            System.out.println("Sound effect not found!");
        }
        switchToTetris((Node) actionEvent.getSource(), ArcadeMode.TETRIS_MARATHON);
    }

    public void line6(ActionEvent actionEvent) {
        mainMenuTheme.stop();
    }

    static void switchToTetris(Node source, ArcadeMode mode) {
        SceneSwitcher.switchTo(source, "tetris-view.fxml", "Tetris", ignored -> {
            var controller = new TetrisController();
            controller.setGameMode(mode);
            return controller;
        });
    }

    public void openBlitz(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        URL resource = getClass().getResource(
                "/edu/farmingdale/csc311capstone/TetrisSoundsEffects/startGame.wav"
        );

        if(resource != null){
            startSound = new AudioClip(resource.toExternalForm());
            startSound.play();
        } else {
            System.out.println("Sound effect not found!");
        }
        switchToTetris((Node) actionEvent.getSource(), ArcadeMode.TETRIS_BLITZ);
    }

    @FXML
    public void openBoard(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        SceneSwitcher.switchTo((Node) actionEvent.getSource(), "tetris-board.fxml", "Tetris");
    }
}
