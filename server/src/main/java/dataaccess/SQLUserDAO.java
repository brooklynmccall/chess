package dataaccess;

import model.UserData;
import org.mindrot.jbcrypt.BCrypt;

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
                    String passwordHash = rs.getString("password");
                    String email = rs.getString("email");

                    return new UserData(new_username, passwordHash, email);

                }
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
    }

    @Override
    public UserData createUser(String username, String password, String email) {
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());
        UserData user = new UserData(username, passwordHash, email);
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("INSERT INTO users (username, password, email) VALUES(?, ?, ?)")) {
                preparedStatement.setString(1, username);
                preparedStatement.setString(2, passwordHash);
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
