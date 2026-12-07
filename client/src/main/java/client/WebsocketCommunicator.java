package client;

import com.google.gson.Gson;
import exception.ResponseException;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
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

        } catch (URISyntaxException | DeploymentException | IOException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        this.session = session;

        this.session.addMessageHandler(String.class, json -> {
            ServerMessage message = new Gson().fromJson(json, ServerMessage.class);
            switch (message.getServerMessageType()) {
                case LOAD_GAME -> {
                    LoadGameMessage loadMsg = new Gson().fromJson(json, LoadGameMessage.class);
                    observer.notify(loadMsg);
                }
                case NOTIFICATION -> {
                    NotificationMessage notifyMsg = new Gson().fromJson(json, NotificationMessage.class);
                    observer.notify(notifyMsg);
                }
                case ERROR -> {
                    ErrorMessage errorMsg = new Gson().fromJson(json, ErrorMessage.class);
                    observer.notify(errorMsg);
                }
            }
            observer.notify(message);
        });
    }

    public void send(UserGameCommand command) throws ResponseException {
        try {
            String json = new Gson().toJson(command);
            this.session.getBasicRemote().sendText(json);
        } catch (IOException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

}
