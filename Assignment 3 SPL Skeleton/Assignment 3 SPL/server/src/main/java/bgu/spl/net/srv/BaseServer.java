package bgu.spl.net.srv;

import bgu.spl.net.api.MessageEncoderDecoder;
import bgu.spl.net.api.MessagingProtocol;
import bgu.spl.net.api.StompMessagingProtocol;
import bgu.spl.net.impl.stomp.StompMessagingProtocolImpl;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Supplier;

public abstract class BaseServer<T> implements Server<T> {

    private final int port;
    private final Supplier<MessagingProtocol<T>> protocolFactory;
    private final Supplier<MessageEncoderDecoder<T>> encdecFactory;
    private ServerSocket sock;

    private int connectionIdCounter = 0;
    private ConnectionsImpl<T> connections;

    public BaseServer(
            int port,
            Supplier<MessagingProtocol<T>> protocolFactory,
            Supplier<MessageEncoderDecoder<T>> encdecFactory) {

        this.port = port;
        this.protocolFactory = protocolFactory;
        this.encdecFactory = encdecFactory;
		this.sock = null;
        this.connections = new ConnectionsImpl<>();
    }

    @Override
    public void serve() {

        try (ServerSocket serverSock = new ServerSocket(port)) {
			System.out.println("Server started");

            this.sock = serverSock; //just to be able to close

            while (!Thread.currentThread().isInterrupted()) {

                Socket clientSock = serverSock.accept();

                // Create a new protocol and encoder/decoder instance for the connection
                MessagingProtocol<T> protocol = protocolFactory.get();
                MessageEncoderDecoder<T> encdec = encdecFactory.get();

                // Initiating StompMessagingProtocol start method
                if (protocol instanceof StompMessagingProtocol) {
                    ((StompMessagingProtocol) protocol).start(connectionIdCounter, (Connections<String>)connections); //asume T is String
                }

                //Create a new ConnectionHandler for the client
                BlockingConnectionHandler<T> handler = new BlockingConnectionHandler<>(
                        clientSock,
                        encdec,
                        protocol);
                
                // Add the handler to the connections map
                if(protocol instanceof StompMessagingProtocol){
                    connections.addConnection(connectionIdCounter, handler);
                    connectionIdCounter++;
                }
                execute(handler);
            }
        } catch (IOException ex) {
        }

        System.out.println("server closed!!!");
    }

    @Override
    public void close() throws IOException {
		if (sock != null)
			sock.close();
    }

    protected abstract void execute(BlockingConnectionHandler<T>  handler);

}
