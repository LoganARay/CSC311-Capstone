package edu.farmingdale.csc311capstone;

import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

import java.util.Objects;

/** Loads and validates horizontal pixel-art strips before a cabinet starts. */
public final class PixelSprites {
    private PixelSprites() {}

    public static Image[] strip(String resource, int width, int height, int frames) {
        var url = Objects.requireNonNull(PixelSprites.class.getResource(resource), resource);
        Image sheet = new Image(url.toExternalForm(), false);
        var pixels = sheet.getPixelReader();
        if (sheet.isError() || pixels == null || sheet.getWidth() != width * frames || sheet.getHeight() != height) {
            throw new IllegalArgumentException("Invalid pixel-art sheet " + resource, sheet.getException());
        }
        Image[] images = new Image[frames];
        for (int frame = 0; frame < frames; frame++) {
            images[frame] = frames == 1 ? sheet : new WritableImage(pixels, frame * width, 0, width, height);
        }
        return images;
    }
}
