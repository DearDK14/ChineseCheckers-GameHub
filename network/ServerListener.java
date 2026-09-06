package network;

/**
 * Callback interface implemented by the client UI layer.
 * Every method is invoked from the network read thread, so
 * implementations must hop back onto the Swing Event Dispatch
 * Thread (e.g. via SwingUtilities.invokeLater) before touching
 * any UI components.
 */
public interface ServerListener {

    /** Called for every raw, pipe-delimited line the server sends. */
    void onServerMessage(String rawMessage);

    /** Called if the socket is closed or the connection drops. */
    void onDisconnected();
}
