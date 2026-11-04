package dataaccess.sql;

import dataaccess.*;
import org.junit.jupiter.api.Test;
import service.ClearService;
import service.LogoutService;
import service.RegisterService;
import service.request.RegisterRequest;
import service.result.RegisterResult;

import static org.junit.jupiter.api.Assertions.*;

public class LogoutTest {

    static UserDAO userDAO = new SQLUserDAO();
    static AuthDAO authDAO = new SQLAuthDAO();
    static GameDAO gameDAO = new SQLGameDAO();

    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final LogoutService LOGOUT_SERVICE = new LogoutService(authDAO);
    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);

    void clear() throws DataAccessException {
        CLEAR_SERVICE.clear();
    }

    @Test
    void testLogoutUserSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException {
        clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harry = REGISTER_SERVICE.register(harryRequest);

        assertNotNull(authDAO.getAuth(harry.authToken()));
        assertDoesNotThrow(() -> LOGOUT_SERVICE.logout(harry.authToken()));
        assertNull(authDAO.getAuth(harry.authToken()));
    }

    @Test
    void testLogoutUsersFailure() throws DataAccessException {
        clear();
        assertThrows(UnauthorizedException.class, () -> LOGOUT_SERVICE.logout("Alohamora"));
        assertThrows(UnauthorizedException.class, () -> LOGOUT_SERVICE.logout("Wingardium leviosa"));
        assertThrows(UnauthorizedException.class, () -> LOGOUT_SERVICE.logout("Expelliarmus"));
    }

}
