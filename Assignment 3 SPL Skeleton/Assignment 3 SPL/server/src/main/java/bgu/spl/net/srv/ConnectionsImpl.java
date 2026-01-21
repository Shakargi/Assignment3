package bgu.spl.net.srv;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

public class ConnectionsImpl<T> implements Connections<T> {
    // Maps connection IDs to their respective ConnectionHandlers
    private final ConcurrentHashMap<Integer, ConnectionHandler<T>> activeConnections;
    
    // Maps channel names to lists of subscribed connection IDs
    private final ConcurrentHashMap<String, List<Integer>> channelSubscriptions;

    public ConnectionsImpl() {
        this.activeConnections = new ConcurrentHashMap<>();
        this.channelSubscriptions = new ConcurrentHashMap<>();
    }

    public void addConnection(int connectionId, ConnectionHandler<T> handler) {
        activeConnections.put(connectionId, handler);
    }

    @Override
    public boolean send(int connectionId, T msg) {  // send to a specific client
        ConnectionHandler<T> handler = activeConnections.get(connectionId);
        if (handler != null) {
            handler.send(msg);
            return true;
        }
        return false;
    }

    @Override
    public void send(String channel, T msg) {   // send to all clients subscribed to the channel
        List<Integer> subscribers = channelSubscriptions.get(channel);
        if (subscribers != null) {
            for (Integer connectionId : subscribers) {
                send(connectionId, msg);
            }
        }
    }

    @Override
    public void disconnect(int connectionId) {
        activeConnections.remove(connectionId);
        // Remove connectionId from all channel subscriptions
        for (List<Integer> subscribers : channelSubscriptions.values()) {
            subscribers.remove(Integer.valueOf(connectionId));
        }
    }

    // Methods to manage subscriptions
    public void subscribe(String channel, int connectionId) {
        channelSubscriptions.putIfAbsent(channel, new CopyOnWriteArrayList<>());
        channelSubscriptions.get(channel).add(connectionId);
    }

    public void unsubscribe(String channel, int connectionId) {
        List<Integer> subscribers = channelSubscriptions.get(channel);
        if (subscribers != null) {
            subscribers.remove(Integer.valueOf(connectionId));
        }
    }

}