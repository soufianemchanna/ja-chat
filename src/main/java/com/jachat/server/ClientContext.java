package com.jachat.server;

import com.jachat.common.AppConfig;
import com.jachat.common.MessageChannel;
import com.jachat.common.constants.MessageType;
import com.jachat.common.constants.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Socket;
import java.util.ArrayDeque;
import java.util.Deque;

public class ClientContext {
    private final Socket socket;
    private final MessageChannel channel;
    private String username;
    private Role role;
    private boolean muted;
    private volatile boolean running = true;
    private volatile long lastPongTime;
    private final Deque<Long> messageTimestamps = new ArrayDeque<>();
    private static final Logger log = LoggerFactory.getLogger(ClientContext.class);



    public ClientContext(Socket socket) throws IOException {
        this.socket = socket;
        this.channel = new MessageChannel(socket);
        this.muted = false;
    }

    public MessageChannel getChannel() {return channel;}

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public long getLastPongTime() {
        return lastPongTime;
    }

    public void setLastPongTime(long lastPongTime) {
        this.lastPongTime = lastPongTime;
    }

    public boolean isAdmin(){return role == Role.ADMIN;}

    public void shutdown(){
        if (!running) return;
        running = false;
        try {
            channel.close();
            socket.close();
        } catch (IOException ioException) {
            log.error(ioException.getMessage(),ioException);
        }
        finally {
            ClientRegistry.remove(this);
        }
    }

    public void startHeartbeatMonitor(){
        Thread heartbeatThread = new Thread(() -> {
            lastPongTime = System.currentTimeMillis();

            while (running) {
                try {
                    channel.send(MessageType.PING, "SERVER", "Send PING");
                    Thread.sleep(AppConfig.HEARTBEAT_INTERVAL);

                    if (System.currentTimeMillis() - lastPongTime > AppConfig.HEARTBEAT_TIMEOUT) {
                        shutdown();
                        return;
                    }
                } catch (InterruptedException | IOException exception) {
                    log.error("Error in heartbeat monitor for {}: {}", username, exception.getMessage());
                    shutdown();
                }
            }
        });
        heartbeatThread.setDaemon(true);
        heartbeatThread.start();
    }

    public boolean checkRateLimit() {
        long now = System.currentTimeMillis();
        while(!messageTimestamps.isEmpty() && now - messageTimestamps.peekFirst() > 5000){
            messageTimestamps.pollFirst();
        }
        if(messageTimestamps.size() > AppConfig.MAX_MESSAGES_PER_SECOND){
            return false;
        }
        messageTimestamps.addLast(now);
        return true;
    }



}
