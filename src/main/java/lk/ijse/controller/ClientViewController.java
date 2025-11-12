package lk.ijse.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.nio.file.Files;

public class ClientViewController {

    @FXML
    private TextArea chatArea;
    @FXML
    private TextField messageField;
    @FXML
    private ImageView imageView; // shows sent image
    @FXML
    private ImageView imageView1; // shows received image
    @FXML
    private Button btnSendImage;

    private Socket socket;
    private DataInputStream inputStream;
    private DataOutputStream outputStream;

    public void initialize() {
        connectToServer();
    }

    /**
     * Connect to the chat server
     */
    private void connectToServer() {
        new Thread(() -> {
            try {
                socket = new Socket("127.0.0.1", 8085);
                inputStream = new DataInputStream(socket.getInputStream());
                outputStream = new DataOutputStream(socket.getOutputStream());

                Platform.runLater(() -> chatArea.appendText("✅ Connected to server!\n"));

                // Start receiving messages/images
                new Thread(this::receiveData).start();

            } catch (IOException e) {
                Platform.runLater(() -> chatArea.appendText("❌ Connection failed: " + e.getMessage() + "\n"));
            }
        }).start();
    }

    /**
     * Receive messages or images from server
     */
    private void receiveData() {
        try {
            while (true) {
                String type = inputStream.readUTF();

                if (type.equals("TEXT")) {
                    String message = inputStream.readUTF();
                    Platform.runLater(() -> chatArea.appendText("Server: " + message + "\n"));

                } else if (type.equals("IMAGE")) {
                    int length = inputStream.readInt();
                    byte[] imageBytes = new byte[length];
                    inputStream.readFully(imageBytes);

                    ByteArrayInputStream bais = new ByteArrayInputStream(imageBytes);
                    Image image = new Image(bais);

                    Platform.runLater(() -> {
                        chatArea.appendText("📷 Image received from server.\n");
                        imageView1.setImage(image);
                    });
                }
            }
        } catch (IOException e) {
            Platform.runLater(() -> chatArea.appendText("⚠️ Connection closed.\n"));
        }
    }

    /**
     * Send a text message to server
     */
    @FXML
    public void sendMessage(ActionEvent event) {
        String message = messageField.getText().trim();
        if (message.isEmpty()) return;

        try {
            outputStream.writeUTF("TEXT");
            outputStream.writeUTF(message);
            outputStream.flush();

            chatArea.appendText("You: " + message + "\n");
            messageField.clear();
        } catch (IOException e) {
            chatArea.appendText("❌ Failed to send message.\n");
        }
    }

    /**
     * Send an image to server
     */
    @FXML
    public void btnSendImage(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Image");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File file = fileChooser.showOpenDialog(new Stage());
        if (file == null) {
            chatArea.appendText("⚠️ No file selected.\n");
            return;
        }

        try {
            byte[] bytes = Files.readAllBytes(file.toPath());

            outputStream.writeUTF("IMAGE");
            outputStream.writeInt(bytes.length);
            outputStream.write(bytes);
            outputStream.flush();

            chatArea.appendText("🖼️ You sent an image: " + file.getName() + "\n");
            imageView.setImage(new Image(file.toURI().toString()));

        } catch (IOException e) {
            chatArea.appendText("❌ Failed to send image.\n");
        }
    }
}
