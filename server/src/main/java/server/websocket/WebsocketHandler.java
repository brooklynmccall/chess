package server.websocket;

import io.javalin.websocket.*;
import org.jetbrains.annotations.NotNull;

public class WebsocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connections;

    public WebsocketHandler(ConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        leave(new SessionConnection(ctx.session));
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {

    }

    private void leave(Connection connection) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left the shop", visitorName);
            var notification = new Notification(Notification.Type.DEPARTURE, message);
            connections.broadcastAll(notification);
        }
    }
}