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

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;

public class ServerViewController {

    public Button btnSendImage;
    @FXML
    private TextArea chatArea;
    @FXML
    private TextField messageField;
    @FXML
    private ImageView imageView;  // To show received images
    @FXML
    private ImageView imageView1; // To show sent images

    private ServerSocket serverSocket;
    private Socket clientSocket;
    private DataInputStream inputStream;
    private DataOutputStream outputStream;

    /**
     * Initialize and start the server when the UI loads
     */
    public void initialize() {
        startServer();
    }

    /**
     * Starts the server and waits for a client connection
     */
    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(8085);
                Platform.runLater(() -> chatArea.appendText("✅ Server started. Waiting for client...\n"));

                clientSocket = serverSocket.accept(); // Wait for client
                inputStream = new DataInputStream(clientSocket.getInputStream());
                outputStream = new DataOutputStream(clientSocket.getOutputStream());

                Platform.runLater(() -> chatArea.appendText("🎉 Client connected!\n"));

                // Start listening for messages/images
                new Thread(this::receiveData).start();

            } catch (IOException e) {
                Platform.runLater(() -> chatArea.appendText("❌ Server error: " + e.getMessage() + "\n"));
            }
        }).start();
    }

    /**
     * Continuously receives text or image data from the client
     */
    private void receiveData() {
        try {
            while (true) {
                String type = inputStream.readUTF();

                if (type.equals("TEXT")) {
                    String message = inputStream.readUTF();
                    Platform.runLater(() -> chatArea.appendText("Client: " + message + "\n"));

                } else if (type.equals("IMAGE")) {
                    int length = inputStream.readInt();
                    byte[] imageBytes = new byte[length];
                    inputStream.readFully(imageBytes);

                    ByteArrayInputStream bais = new ByteArrayInputStream(imageBytes);
                    Image image = new Image(bais);
                    Platform.runLater(() -> {
                        chatArea.appendText("📷 Image received from client.\n");
                        imageView.setImage(image);
                    });
                }
            }
        } catch (IOException e) {
            Platform.runLater(() -> chatArea.appendText("⚠️ Connection closed.\n"));
        }
    }

    /**
     * Send a text message to the client
     */
    @FXML
    public void sendMessage(ActionEvent event) {
        String message = messageField.getText().trim();
        if (message.isEmpty()) {
            chatArea.appendText("⚠️ Message cannot be empty.\n");
            return;
        }

        if (outputStream == null) {
            chatArea.appendText("❌ No client connected yet.\n");
            return;
        }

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
     * Send an image to the client
     */
    @FXML
    public void btnSendImage(ActionEvent event) {
        if (outputStream == null) {
            chatArea.appendText("❌ No client connected yet.\n");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Image to Send");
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
            imageView1.setImage(new Image(file.toURI().toString()));

        } catch (IOException e) {
            chatArea.appendText("❌ Failed to send image.\n");
        }
    }
}
