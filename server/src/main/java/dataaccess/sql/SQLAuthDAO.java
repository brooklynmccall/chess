package dataaccess.sql;

import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.DatabaseManager;
import model.AuthData;

import java.sql.Connection;
import java.sql.SQLException;

public class SQLAuthDAO implements AuthDAO {

    @Override
    public AuthData getAuth(String authToken) {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("SELECT authToken, username FROM auths WHERE authToken=?")) {
                preparedStatement.setString(1, authToken);
                try (var rs = preparedStatement.executeQuery()) {
                    if (rs.next()) {
                        String new_authToken = rs.getString("authToken");
                        String username = rs.getString("username");

                        return new AuthData(new_authToken, username);
                    }
                }
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
        return null;
    }

    @Override
    public AuthData createAuth(String username) {
        String authToken = AuthDAO.generateToken();
        AuthData auth = new AuthData(authToken, username);

        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("INSERT INTO auths (authToken, username) VALUES(?, ?)")) {
                preparedStatement.setString(1, authToken);
                preparedStatement.setString(2, username);

                preparedStatement.executeUpdate();

                return auth;
            }
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    @Override
    public boolean deleteAuth(String authToken) {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("DELETE FROM auths WHERE authToken=?")) {
                preparedStatement.setString(1, authToken);
                int numDeleted = preparedStatement.executeUpdate();
                if (numDeleted == 0) {
                    return false;
                }
            }
            return true;
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    @Override
    public void clearAuths() {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("DELETE FROM auths")) {
                preparedStatement.executeUpdate();
            }
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
        }
    }
}
