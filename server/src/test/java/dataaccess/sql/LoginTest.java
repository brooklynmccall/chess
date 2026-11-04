package dataaccess.sql;

import dataaccess.*;
import org.junit.jupiter.api.Test;
import service.ClearService;
import service.LoginService;
import service.LogoutService;
import service.RegisterService;
import service.request.LoginRequest;
import service.request.RegisterRequest;
import service.result.LoginResult;
import service.result.RegisterResult;

import static org.junit.jupiter.api.Assertions.*;

public class LoginTest {

    static UserDAO userDAO = new SQLUserDAO();
    static AuthDAO authDAO = new SQLAuthDAO();
    static GameDAO gameDAO = new SQLGameDAO();

    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final LoginService LOGIN_SERVICE = new LoginService(userDAO, authDAO);
    static final LogoutService LOGOUT_SERVICE = new LogoutService(authDAO);
    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);

    void clear() throws DataAccessException {
        CLEAR_SERVICE.clear();
    }

    @Test
    void testLogoutUsersSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        clear();

        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harry = REGISTER_SERVICE.register(harryRequest);

        LOGOUT_SERVICE.logout(harry.authToken());

        LoginResult harryLogin = LOGIN_SERVICE.login(new LoginRequest("hpotter", "jameslilyharry"));
        assertNotNull(authDAO.getAuth(harryLogin.authToken()));
    }

    @Test
    void testLogoutUsersFailure() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        clear();
        RegisterRequest dracoRequest = new RegisterRequest("dmalfoy", "pottermustdie", "draco.malfoy@hogwarts.edu");
        RegisterResult draco = REGISTER_SERVICE.register(dracoRequest);

        LOGOUT_SERVICE.logout(draco.authToken());

        assertThrows(UnauthorizedException.class, () -> LOGIN_SERVICE.login(new LoginRequest("dmalfoy", "ilovevoldy")));
        assertNull(authDAO.getAuth(draco.authToken()));

        assertThrows(UnauthorizedException.class, () -> LOGIN_SERVICE.login(new LoginRequest("llovegood", "thequibbler")));

    }

}
