package com.jachat.server;

import com.jachat.common.constants.MessageType;
import com.jachat.common.constants.Messages;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ClientRegistry {
    private static final Set<ClientContext> clients = Collections.synchronizedSet(new HashSet<>());

    private ClientRegistry() {}

    public static void add(ClientContext ctx){
        clients.add(ctx);
    }

    public static void remove(ClientContext ctx){
        clients.remove(ctx);
    }

    public static ClientContext findByUsername(String username){
        synchronized (clients){
            return clients.stream().filter(c -> c.getUsername().equals(username)).findFirst().orElse(null);
        }
    }

    public static void broadcast(String sender, String messageToSend, ClientContext exceptClient) throws IOException {
        synchronized (clients){
            for (ClientContext ctx : clients){
                if (ctx != exceptClient){
                    ctx.getChannel().send(MessageType.CHAT, sender, messageToSend);
                }
            }
        }
    }
    public static int size(){
        return clients.size();
    }

    public static String usersList(boolean isAdmin){
        String users;

        synchronized (clients) {
            if(isAdmin) {
                users = clients.stream()
                        .map(c -> c.getUsername() + " - " + c.getRole() + (c.isMuted() ? " (muted)" : ""))
                        .reduce((a, b) -> a + "," + b)
                        .orElse("");
            } else{
                users = clients.stream()
                        .filter(c -> !c.isAdmin())
                        .map(c -> c.getUsername() + (c.isMuted() ? " (muted)" : ""))
                        .reduce((a, b) -> a + "," + b)
                        .orElse("");
            }
        }

        return users;
    }

    public static void shutdownAll() throws IOException {
        synchronized (clients) {
            Set<ClientContext> clientsCopy = new HashSet<>(clients);
            for (ClientContext ctx : clientsCopy) {
                ctx.getChannel().send(MessageType.SHUTDOWN, Messages.SERVER,
                        ctx.isAdmin() ? "Server is shutting down by your command." : "Server is shutting down by admin command.");
                ctx.shutdown();
            }
            clients.clear();
        }
    }

}
