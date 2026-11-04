package dataaccess;

import model.AuthData;

import java.util.UUID;

public interface AuthDAO {

    AuthData getAuth (String authToken) throws DataAccessException;
    AuthData createAuth (String username) throws DataAccessException;
    boolean deleteAuth (String authToken) throws DataAccessException;
    void clearAuths () throws DataAccessException;

    static String generateToken() {
        return UUID.randomUUID().toString();
    }

}
