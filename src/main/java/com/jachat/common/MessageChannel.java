package com.jachat.common;

import com.jachat.common.constants.MessageType;

import java.io.*;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class MessageChannel {
    private final BufferedWriter out;
    private final BufferedReader in;

    public MessageChannel(Socket socket) throws IOException {
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    public synchronized void send(MessageType messageType, String sender, String payload, boolean isFromServer) throws IOException {
        if(!payload.isBlank() && !sender.isBlank() && isFromServer) {
            payload = chatMessageFormat(sender, payload, messageType);
        }
        Message message = new Message(messageType, sender, payload);
        String json = JsonUtil.toJson(message);
        out.write(json);
        out.newLine();
        out.flush();
    }

    public synchronized void send(MessageType messageType, String sender, String payload) throws IOException {
        send(messageType, sender, payload, true);
    }

    public Message receive() throws IOException {
        String json = in.readLine();
        if(json == null) return null;
        return JsonUtil.fromJson(json, Message.class);
    }

    public void close() throws IOException {
        in.close();
        out.close();
    }

    private String chatMessageFormat(String sender, String messageToSend, MessageType messageType) {
        String timeOfMessage = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        switch(messageType) {
            case PRIVATE -> messageToSend = "(Private) " + messageToSend;
            case ERROR -> messageToSend = "(Error) " + messageToSend;
            case USERS -> {
                StringBuilder users = new StringBuilder("Connected users: ");
                String[] userList = messageToSend.split(",");
                for (String user : userList) {
                    users.append(String.format("%n- %s", user));
                }
                messageToSend = users.toString();

            }
            default -> {
                // No additional formatting for other message types
            }

        }
        return "[" + timeOfMessage + "] " + sender + ": " + messageToSend;
    }
}
