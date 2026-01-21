package bgu.spl.net.impl.stomp;
import bgu.spl.net.api.MessageEncoderDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class StompEncoderDecoder implements MessageEncoderDecoder<String> {
    private byte[] bytes = new byte[1024]; //start with 1k
    private int len = 0;
    private static final byte DELIMITER = '\0';

    @Override
    public String decodeNextByte(byte nextByte) {
        if (nextByte == DELIMITER) {
            return popString();
        }

        pushByte(nextByte);
        return null;
    }

    @Override
    public byte[] encode(String message) {  //assumem the delimiter is added in the message
        return (message).getBytes(StandardCharsets.UTF_8);
    }

    private void pushByte(byte nextByte) {
        if (len >= bytes.length) {
            bytes = Arrays.copyOf(bytes, len * 2);
        }

        bytes[len++] = nextByte;
    }

    private String popString() {    //convert the bytes to string, until the delimiter
        String message = new String(bytes, 0, len, StandardCharsets.UTF_8);
        len = 0;
        return message;
    }
}
