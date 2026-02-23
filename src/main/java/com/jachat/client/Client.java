package com.jachat.client;

import com.jachat.common.AppConfig;
import com.jachat.common.Message;
import com.jachat.common.MessageChannel;
import com.jachat.common.constants.MessageType;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;
import org.slf4j.Logger;

public class Client {

    private final Socket socket;
    private final MessageChannel channel;
    private String username;
    private volatile boolean closed = false;
    private static final Logger log = LoggerFactory.getLogger(Client.class);


    public Client(Socket socket, String username) throws IOException {
        this.socket = socket;
        this.username = username;
        this.channel = new MessageChannel(socket);
    }

    public void start() throws IOException {
        sendUsername();
        listenForMessages();
        sendMessages();
    }

    private void sendUsername() throws IOException {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            channel.send(MessageType.HANDSHAKE, username, "Handshake this username", false);

            Message response = channel.receive();

            if (response == null){
                throw new IOException("Server closed connection during handshake");
            }

            if (response.type() == MessageType.HANDSHAKE_OK){
                break;
            }
            else if (response.type() == MessageType.ERROR){
                System.out.println(response.payload());
                closeEverything();
                System.exit(0);
            }
            else{
                System.out.println(response.payload());
                System.out.print("Enter a different username: ");
                username = scanner.nextLine();
            }
        }

    }

    private void sendMessages() {
        try(Scanner scanner = new Scanner(System.in)) {
            while (!closed) {
                String input = scanner.nextLine();

                if(input.startsWith("/")){
                    handleCommand(input);
                }else {
                    channel.send(MessageType.CHAT, username, input, false);
                }

            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        finally {
            closeEverything();
        }
    }

    private void listenForMessages() {
        new Thread(() -> {
            try {
                Message msg;
                while ((msg = channel.receive()) != null) {
                    switch (msg.type()) {
                        case PING -> channel.send(MessageType.PONG, username, "Return PONG", false);
                        case KICK, SHUTDOWN -> {
                            System.out.println(msg.payload());
                            closeEverything();
                            System.exit(0);
                        }

                        default ->
                                System.out.println(msg.payload());
                    }
                }
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            } finally {
                closeEverything();
            }
        }).start();
    }

    private void closeEverything() {
        if (closed) return;
        closed = true;

        try { channel.close(); } catch (IOException ioException) {log.error(ioException.getMessage(),ioException);}
        try { socket.close(); } catch (IOException ioException) {log.error(ioException.getMessage(),ioException);}
    }


    private void handleCommand(String command) throws IOException {
        if("/exit".equals(command)){
            channel.send(MessageType.EXIT, username, "Client is exiting", false);
            closed = true;
            return;
        }
        if ("/users".equals(command)){
            channel.send(MessageType.USERS, username, "Requesting user list", false);
            return;
        }
        if(command.startsWith("/private ")){
            channel.send(MessageType.PRIVATE, username, command.substring(9), false);
            return;
        }
        if(command.startsWith("/rename ")){
            String newName = command.substring(8);
            channel.send(MessageType.RENAME, username, newName, false);
            return;
        }
        if(command.startsWith("/mute ")){
            String userToMute = command.substring(6);
            channel.send(MessageType.MUTE, username, userToMute, false);
            return;
        }
        if(command.startsWith("/unmute ")){
            String userToUnmute = command.substring(8);
            channel.send(MessageType.UNMUTE, username, userToUnmute, false);
            return;
        }
        if("/who".equals(command)){
            channel.send(MessageType.WHO, username, "Admin asks who's connected", false);
            return;
        }
        if(command.startsWith("/kick ")){
            String userToKick = command.substring(6);
            channel.send(MessageType.KICK, username, userToKick, false);
            return;
        }
        if("/shutdown".equals(command)){
            channel.send(MessageType.SHUTDOWN, username,"Admin request to shutdown the server", false);
            return;
        }
        System.out.println("Unknown command: " + command);


    }

    public static void main(String[] args) {
        String username = null;
        // If username is provided as a command line argument use it otherwise prompt the user to enter a username
        if (args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if ("-u".equals(args[i]) && i + 1 < args.length) {
                    username = args[i + 1];
                }
            }

            if (username == null) {
                System.out.println("Usage: client -u <username>");
                return;
            }
        } else {
            Scanner scanner = new Scanner(System.in);
            System.out.print("Enter your login: ");
            username = scanner.nextLine();
        }

        try {
            Socket socket = new Socket(AppConfig.HOST, AppConfig.PORT);
            Client client = new Client(socket, username);

            Runtime.getRuntime().addShutdownHook(new Thread(client::closeEverything));

            client.start();
        } catch (Exception e) {
            log.error("Error connecting to server: {}", e.getMessage());
        }
    }
}
