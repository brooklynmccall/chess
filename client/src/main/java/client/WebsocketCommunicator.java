package client;

import com.google.gson.Gson;
import exception.ResponseException;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;


public class WebsocketCommunicator extends Endpoint {

    private Session session;
    private ServerMessageObserver observer;

    public WebsocketCommunicator(String url, ServerMessageObserver observer) throws ResponseException {
        this.observer = observer;

        try {
            url = url.replace("http", "ws");
            URI uri = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, uri);

            this.session.addMessageHandler(String.class, message -> {
                ServerMessage notification = new Gson().fromJson(message, ServerMessage.class);
                observer.notify(notification);
            });
        } catch (URISyntaxException | DeploymentException | IOException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) { }

    @OnMessage
    public void onReceiveMessage(String json) {
        ServerMessage msg = new Gson().fromJson(json, ServerMessage.class);
        observer.notify(msg);
    }

    public void send(UserGameCommand command) throws ResponseException {
        try {
            // String json = new Gson().toJson(command);
            String json = "testing";
            this.session.getBasicRemote().sendText(json);
        } catch (IOException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

}
