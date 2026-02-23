package com.jachat.server;

import com.jachat.common.AppConfig;
import com.jachat.common.MessageChannel;
import com.jachat.common.constants.MessageType;
import com.jachat.common.constants.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;


public class Server {
    private final ServerSocket serverSocket;
    private volatile boolean running = true;
    private static final Logger log = LoggerFactory.getLogger(Server.class);

    private final ThreadPoolExecutor clientPool = new ThreadPoolExecutor(
            AppConfig.MAX_CLIENTS,
            AppConfig.MAX_CLIENTS,
            0L,
            TimeUnit.MILLISECONDS,
            new SynchronousQueue<>(),
            new ThreadPoolExecutor.AbortPolicy()
    );

    public Server(int port) throws IOException {
        this.serverSocket = new ServerSocket(port);
    }

    public void stopServer() {
        running = false;
        clientPool.shutdownNow();
        closeServerSocket();
    }

    private void startServer() {
        log.info("Server started on port {}. Waiting for clients...", serverSocket.getLocalPort());

        try {
            while (running) {
                Socket socket = serverSocket.accept();
                log.info("Client connected: {}", socket.getRemoteSocketAddress());
                try {
                    ClientHandler clientHandler = new ClientHandler(socket);
                    clientPool.execute(clientHandler);
                } catch (RejectedExecutionException e) {
                    rejectClient(socket);
                }
            }
        } catch (Exception e) {
            if (running) {
                log.error("Server error: {}", e.getMessage());
            }
        } finally {
            closeServerSocket();
        }
    }



    private void closeServerSocket() {
        try {
            if (!serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ioException) {
            log.error("Error closing server socket: {}", ioException.getMessage());
        }
    }

    private void rejectClient(Socket socket){
        try {
            MessageChannel channel = new MessageChannel(socket);
            channel.send(MessageType.ERROR, Messages.SERVER, "Server is full. Try again later.");
            socket.shutdownOutput();
            Thread.sleep(1000);
            channel.close();
            socket.close();
        } catch (Exception e) {
            log.error("Error rejecting client: {}", e.getMessage());
        }
    }

    public static void main(String[] args) {
        try {
            Server server = new Server(AppConfig.PORT);
            ServerContext.set(server);
            // Graceful shutdown (Ctrl + C)
            Runtime.getRuntime().addShutdownHook(new Thread(server::stopServer));

            server.startServer();
        } catch (Exception e) {
            log.error("Could not start server : {}", e.getMessage());
        }
    }
}
