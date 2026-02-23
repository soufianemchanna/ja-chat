package com.jachat.server;

import com.jachat.common.AppConfig;
import com.jachat.common.Message;
import com.jachat.common.constants.MessageType;
import com.jachat.common.constants.Messages;
import com.jachat.common.constants.Role;

import java.io.IOException;

public class ClientService {

    public void handleMessage(ClientContext context, Message message) throws IOException {
        switch (message.type()){
            case HANDSHAKE -> handshake(context, message);
            case USERS -> listUsers(context);
            case RENAME -> rename(context, message.payload());
            case PRIVATE -> sendPrivate(context, message.payload());
            case CHAT -> chat(context, message.payload());
            case PONG -> context.setLastPongTime(System.currentTimeMillis());
            case WHO -> who(context);
            case KICK -> kick(context, message.payload());
            case MUTE -> muteToggle(context, message.payload(), true);
            case UNMUTE -> muteToggle(context, message.payload(), false);
            case SHUTDOWN -> shutdownServer(context);
            case EXIT -> {
                context.shutdown();
                ClientRegistry.broadcast(Messages.SERVER, context.getUsername() + " has left the chat.", null);
            }
            default -> context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Unknown message type");
        }
    }

    private void shutdownServer(ClientContext context) throws IOException {
        if(!context.isAdmin()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.NO_PERMISSION);
            return;
        }
        ClientRegistry.shutdownAll();
        ServerContext.stop();
    }

    private void muteToggle(ClientContext context, String toToggle, boolean mute) throws IOException {
        if(!context.isAdmin()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.NO_PERMISSION);
            return;
        }
        if(toToggle.trim().isEmpty()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Invalid mute format. Use: /mute <username> or /unmute <username>");
            return;
        }
        ClientContext toToggleClient = ClientRegistry.findByUsername(toToggle);

        if (toToggleClient != null && !toToggleClient.isAdmin()) {
            toToggleClient.setMuted(mute);
            String action = mute ? "muted" : "unmuted";
            toToggleClient.getChannel().send(MessageType.MUTE, Messages.SERVER, "You have been " + action + " by an admin.");
            ClientRegistry.broadcast( Messages.SERVER, toToggle + " has been " + action + " by an admin.", toToggleClient);

        } else {
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "User " + toToggle + " not found or is an admin.");
        }

    }

    private void kick(ClientContext context, String toKick) throws IOException {
        if(!context.isAdmin()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.NO_PERMISSION);
            return;
        }

        if(toKick.trim().isEmpty()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Invalid kick format. Use: /kick <username>:<reason>");
            return;
        }

        String[] parts = toKick.split(":", 2);
        String usernameToKick = parts[0];
        ClientContext targetContext = ClientRegistry.findByUsername(usernameToKick);
        String reason = parts.length > 1 ? parts[1] : "No reason provided";


        if (targetContext != null && !targetContext.isAdmin()) {
            targetContext.getChannel().send(MessageType.KICK, Messages.SERVER, "You have been kicked by an admin. Reason: " + (!reason.isBlank() ? reason : "No reason provided."));
            targetContext.shutdown();
            ClientRegistry.broadcast(Messages.SERVER, usernameToKick + " has been kicked by an admin. Reason: " + (!reason.isBlank() ? reason : "No reason provided."), null);
        } else {
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "User " + usernameToKick + " not found or is an admin.");
        }

    }

    private void who(ClientContext context) throws IOException {
        if(!context.isAdmin()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.NO_PERMISSION);
            return;
        }
        context.getChannel().send(
                MessageType.USERS,
                Messages.SERVER,
                ClientRegistry.usersList(true)
        );
    }

    private void sendPrivate(ClientContext context, String privateMessage) throws IOException {
        if (context.isMuted()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.MUTED);
            return;
        }

        String[] parts = privateMessage.split(":", 2);

        if(parts.length < 2){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Invalid private message format. Use: /private <username>:<message>");
            return;
        }

        String target = parts[0];
        String prvMessage = parts[1];

        ClientContext targetContext = ClientRegistry.findByUsername(target);
        if(targetContext == null) {
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "User " + target +
                    " not found.");
            return;
        }
        targetContext.getChannel().send(MessageType.PRIVATE, context.getUsername(), prvMessage);
    }

    private void rename(ClientContext context, String newUsername) throws IOException {
        newUsername = newUsername.trim();
        if(newUsername.isEmpty()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Invalid rename format. Use: /rename <new_username>");
            return;
        }
        if(ClientRegistry.findByUsername(newUsername) != null){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, "Username " + newUsername + " is already taken.");
            return;
        }
        String oldUsername = context.getUsername();
        context.setUsername(newUsername);
        ClientRegistry.broadcast(Messages.SERVER, oldUsername + " has changed their name to " + newUsername, null);
        
    }

    private void listUsers(ClientContext context) throws IOException {
        context.getChannel().send(MessageType.USERS, Messages.SERVER, ClientRegistry.usersList(false));
    }

    private void handshake(ClientContext context, Message message) throws IOException {
        if(message.sender().trim().isEmpty()){
            context.getChannel().send(MessageType.HANDSHAKE_KO, Messages.SERVER, "Login cannot be empty");
            return;
        }

        String[] parts = message.sender().split(":",2);
        String username = parts[0];
        String password = parts.length > 1 ? parts[1] : "";
        context.setRole(password.equals(AppConfig.ADMIN_PASSWORD) ? Role.ADMIN : Role.USER);

        if(ClientRegistry.findByUsername(username) == null){
            context.setUsername(username);
            ClientRegistry.add(context);
            context.startHeartbeatMonitor();
            context.getChannel().send(MessageType.HANDSHAKE_OK, Messages.SERVER, "OK");
            ClientRegistry.broadcast(Messages.SERVER, username + " has entered the chat!", null);
        } else {
            context.getChannel().send(MessageType.HANDSHAKE_KO, Messages.SERVER, "Username " + username + " is already taken.");
        }
    }

    private void chat(ClientContext context, String payload) throws IOException {
        if(context.isMuted()){
            context.getChannel().send(MessageType.ERROR, Messages.SERVER, Messages.MUTED);
            return;
        }
        ClientRegistry.broadcast(context.getUsername(), payload, null);
    }
}
