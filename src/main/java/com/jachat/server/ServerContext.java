package com.jachat.server;

public class ServerContext {
    private static Server server;


    private ServerContext() {}

    public static void set(Server srv) {
        server = srv;
    }

    public static void stop() {
        if (server != null) {
            server.stopServer();
        }
    }
}
