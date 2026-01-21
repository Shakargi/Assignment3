package bgu.spl.net.impl.stomp;

import java.util.HashMap;
import java.util.Map;

import javax.xml.crypto.Data;

import bgu.spl.net.api.StompMessagingProtocol;
import bgu.spl.net.impl.data.LoginStatus;
import bgu.spl.net.impl.data.Database;
import bgu.spl.net.srv.Connections;


public class StompMessagingProtocolImpl implements StompMessagingProtocol<String> {

    private int connectionId;
    private Connections<String> connections;
    private boolean shouldTerminate = false;
    private boolean isConnected = false; 
    private String currentUser = null;

    @Override
    public void start(int connectionId, bgu.spl.net.srv.Connections<String> connections) {
        this.connectionId = connectionId;
        this.connections = connections;
    }

    @Override
    public String process(String message) {
        System.out.println("Receiving message: " + message);

        /**1. Parsing
         * 2. Processing 
         * 3. Doing the command
         * */ 
        String[] lines = message.split("\n");
        if (lines.length == 0) {
            return null; // Empty message
        }

        String command = lines[0];
        Map<String, String> headers = new HashMap<>();
        String body = "";

        // Parse headers
        int i = 1;
        while (i < lines.length && !lines[i].isEmpty()) {
            String[] headerParts = lines[i].split(":", 2);
            if (headerParts.length == 2) {
                headers.put(headerParts[0], headerParts[1]);
            }
            i++;
        }

        // Parse body
        StringBuilder bodyBuilder = new StringBuilder();
        for (int j = i + 1; j < lines.length; j++) {
            bodyBuilder.append(lines[j]); // Append body lines
            bodyBuilder.append("\n");
        }

        if (bodyBuilder.length() > 0) {
                bodyBuilder.setLength(bodyBuilder.length() - 1); // Remove last newline
                body = bodyBuilder.toString();
        }
        // Check if connected for commands other than CONNECT
        if (!isConnected && !command.equals("CONNECT")) {
            sendError("not connected", "You must connect first. ");
            return null;
        }

        switch (command) {
            case "CONNECT":
                handleConnect(headers);  
                break;
            case "SUBSCRIBE":
                handleSubscribe(headers);
                break;
            case "UNSUBSCRIBE":
                handleUnsubscribe(headers); 
                break;
            case "SEND":
                handleSend(headers, body);
                break;
            case "DISCONNECT":
                handleDisconnect(headers);
                break;
        }
        return null; // No response message
    }

    @Override
    public boolean shouldTerminate() {
        return shouldTerminate;
    }

    private void handleConnect(Map<String, String> headers) {
        // Handle CONNECT command
        String login = headers.get("login");
        String passcode = headers.get("passcode");
        String acceptVersion = headers.get("accept-version");
        String host = headers.get("host");

        

        if(login == null || passcode == null){
            sendError("login failed", "CONNECT frame must comtain login and passcode headers");
            return;
        }

        LoginStatus status = Database.getInstance().login(connectionId, login, passcode);

        if (status == LoginStatus.LOGGED_IN_SUCCESSFULLY || status == LoginStatus.ADDED_NEW_USER) {
            // Successful login
            isConnected = true;
            currentUser = login;
            String connectedFrame = "CONNECTED\n" +
                                    "version:1.2\n" +
                                    "\n" +
                                    "\u0000";
            connections.send(connectionId, connectedFrame);
        } else if (status == LoginStatus.ALREADY_LOGGED_IN) {
            sendError("login failed", "User already logged in");
        } else if (status == LoginStatus.WRONG_PASSWORD) {
            sendError("login failed", "Wrong passcode");
        } else  {
            sendError("login failed", "Username is already taken");
        }

    }

    private void handleSubscribe(Map<String, String> headers) {
        // Handle SUBSCRIBE command
        String destination = headers.get("destination");
        String id = headers.get("id");

        if (destination != null) {
            ((bgu.spl.net.srv.ConnectionsImpl<String>) connections).subscribe(destination, connectionId);
        }

        sendReceiptIfNeeded(headers);   // Send receipt if requested   
    }

    private void handleUnsubscribe(Map<String, String> headers) {
        // Handle UNSUBSCRIBE command
        String destination = headers.get("destination");
        String id = headers.get("id");

        if (destination != null) {
            ((bgu.spl.net.srv.ConnectionsImpl<String>) connections).unsubscribe(destination, connectionId);
        }

        sendReceiptIfNeeded(headers);   // Send receipt if requested   
    }

    private void handleSend(Map<String, String> headers, String body) {
        // Handle SEND command
        String destination = headers.get("destination");

        if (destination != null) {
            String messageFrame = "MESSAGE\n" +
                                  "subscription:" + destination + "\n" +
                                  "message-id:" + System.currentTimeMillis() + "\n" +
                                  "destination:" + destination + "\n" +
                                  body + "\n" +
                                  "\u0000";
            connections.send(destination, messageFrame);
        }
    }

    private void handleDisconnect(Map<String, String> headers) {
        // Handle DISCONNECT command
        sendReceiptIfNeeded(headers);
        Database.getInstance().logout(connectionId);
        isConnected = false;
        currentUser = null;
        connections.disconnect(connectionId);
        shouldTerminate = true;
    }

    private void sendReceiptIfNeeded(Map<String, String> headers) {
        String receiptId = headers.get("receipt");
        if (receiptId != null) {
            String receiptFrame = "RECEIPT\n" +
                                  "receipt-id:" + receiptId + "\n" +
                                  "\n" +
                                  "\u0000";
            connections.send(connectionId, receiptFrame);
        }
    }

    private void sendError(String msg, String desciption) {
        String errorFrame = "ERROR\n" +
                            "message:" + msg + "\n" +
                            "\n" +
                            desciption + "\n" +
                            "\u0000";
        connections.send(connectionId, errorFrame);
        shouldTerminate = true;
    }
}
