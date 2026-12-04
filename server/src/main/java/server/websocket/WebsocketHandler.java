package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import websocket.commands.UserGameCommand;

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
        // leave(new SessionConnection(ctx.session));
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        switch (command.getCommandType()) {
            case CONNECT -> connect(command, connection);
            // case MAKE_MOVE -> return;
            // case LEAVE -> leave(connection);
            // case RESIGN -> return;
        }
    }

    private void connect(UserGameCommand command, SessionConnection connection) {
        connections.add(
    }

    private void leave(Connection connection) {
        /* String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left the shop", visitorName);
            var notification = new Notification(Notification.Type.DEPARTURE, message);
            connections.broadcastAll(notification);
        } */
    }
}