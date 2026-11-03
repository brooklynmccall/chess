package dataaccess;

import model.UserData;

import java.sql.Connection;
import java.sql.SQLException;

public class SQLUserDAO implements UserDAO {

    @Override
    public UserData getUser(String username) {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("SELECT username, password, email FROM users WHERE username=?")) {
                preparedStatement.setString(1, username);
                try (var rs = preparedStatement.executeQuery()) {
                    String new_username = rs.getString("username");
                    String password = rs.getString("password");
                    String email = rs.getString("email");

                    return new UserData(new_username, password, email);

                }
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
    }

    @Override
    public UserData createUser(String username, String password, String email) {
        UserData user = new UserData(username, password, email);
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("INSERT INTO users (username, password, email) VALUES(?, ?, ?)")) {
                preparedStatement.setString(1, username);
                preparedStatement.setString(2, password);
                preparedStatement.setString(3, email);

                preparedStatement.executeUpdate();

                return user;
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
    }

    @Override
    public void clearUsers() {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("DELETE FROM users")) {
                preparedStatement.executeUpdate();
            }
        } catch (DataAccessException | SQLException e) {}
    }
}
