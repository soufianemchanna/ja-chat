package com.jachat.common;

import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    public static final int PORT;
    public static final int MAX_CLIENTS;
    public static final String ADMIN_PASSWORD;
    public static final long HEARTBEAT_INTERVAL;
    public static final long HEARTBEAT_TIMEOUT;
    public static final int MAX_MESSAGES_PER_SECOND;
    public static final String HOST;


    static {
        Properties props = new Properties();
        try(InputStream is = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")){
            if(is == null){
                throw new IllegalStateException("Application properties file not found");
            }

            props.load(is);

            PORT = Integer.parseInt(props.getProperty("server.port"));
            MAX_CLIENTS = Integer.parseInt(props.getProperty("server.max-clients"));
            ADMIN_PASSWORD = props.getProperty("admin.password");
            HEARTBEAT_INTERVAL = Long.parseLong(props.getProperty("heartbeat.interval.ms"));
            HEARTBEAT_TIMEOUT = Long.parseLong(props.getProperty("heartbeat.timeout.ms"));
            MAX_MESSAGES_PER_SECOND = Integer.parseInt(props.getProperty("rate-limit.max-messages-per-second"));
            HOST = props.getProperty("server.host");
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }


    private AppConfig()  {};


}
