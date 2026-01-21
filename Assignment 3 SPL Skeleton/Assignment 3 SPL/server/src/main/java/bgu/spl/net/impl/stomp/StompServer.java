package bgu.spl.net.impl.stomp;

import bgu.spl.net.srv.Server;

public class StompServer {

    public static void main(String[] args) {
        // TODO: implement this
        if (args.length < 2) {
            System.out.println("Usage: port server_type(tpc/reactor)");
            return;
        }

        int port = Integer.parseInt(args[0]);
        String serverType = args[1];    

        // Decide which server type to start based on command-line arguments
        
        if (serverType.equals("tpc")) {
            // Initialize and start a thread-per-client server
            
            Server.<String>threadPerClient(port,
                () -> new StompMessagingProtocolImpl(), //protocol factory
                StompEncoderDecoder::new //encoder-decoder factory
            ).serve();
        
        } else if (serverType.equals("reactor")) {
            // Initialize and start a reactor server
            
            Server.<String>reactor(Runtime.getRuntime().availableProcessors(),  //number of threads 
                port, //port
                () -> new StompMessagingProtocolImpl(), //protocol factory
                StompEncoderDecoder::new //encoder-decoder factory
            ).serve();
        } else {
            System.out.println("Unknown server type: " + serverType);
        }
    
    }
}
