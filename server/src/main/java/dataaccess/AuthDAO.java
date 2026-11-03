package dataaccess;

import model.AuthData;

import java.util.UUID;

public interface AuthDAO {

    AuthData getAuth (String authToken);
    AuthData createAuth (String username);
    boolean deleteAuth (String authToken);
    void clearAuths ();

    static String generateToken() {
        return UUID.randomUUID().toString();
    }

}
