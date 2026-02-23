package com.jachat.server;

import com.jachat.common.Message;
import com.jachat.common.constants.MessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private final ClientService clientService;
    private final ClientContext clientContext;
    private static final Logger log = LoggerFactory.getLogger(ClientHandler.class);

    public ClientHandler(Socket socket) throws IOException {
        this.clientContext = new ClientContext(socket);
        this.clientService = new ClientService();
    }

    @Override
    public void run() {
        try {
            Message msgFromClient;

            while (clientContext.isRunning() && (msgFromClient = clientContext.getChannel().receive()) != null) {
                if(!clientContext.checkRateLimit()){
                    clientContext.getChannel().send(MessageType.ERROR, "SERVER", "Rate limit exceeded. Please slow down your messages.");
                    continue;
                }

                if (msgFromClient.type() == null) {
                    continue;
                }

                clientService.handleMessage(clientContext, msgFromClient);
            }
        } catch (IOException ioException) {
            log.error("Connection lost with client: {}. Reason: {}", clientContext.getUsername(), ioException.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error for client {}: {}", clientContext.getUsername(), e.getMessage(), e);
        }
        finally {
            clientContext.shutdown();
        }
    }











}
