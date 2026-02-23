package com.jachat;

import java.util.Arrays;

public class Main {

    public static void main(String[] args) {
        if(args.length == 0){
            System.out.println("Usage:");
            System.out.println(" server");
            System.out.println(" client -u <username>");
            return;
        }

        switch (args[0].toLowerCase()){
            case "server":
                com.jachat.server.Server.main(args);
                break;
            case "client":
                com.jachat.client.Client.main(Arrays.copyOfRange(args, 1, args.length));
                break;
            default:
                System.out.println("Unknown mode: " + args[0]);
                System.out.println("Usage:");
                System.out.println(" server");
                System.out.println(" client -u <username>");
        }
    }
}
