package dataaccess.sql;

import dataaccess.*;
import org.junit.jupiter.api.Test;
import service.ClearService;
import service.RegisterService;
import service.request.RegisterRequest;

import static org.junit.jupiter.api.Assertions.*;

public class RegisterTest {

    static UserDAO userDAO = new SQLUserDAO();
    static AuthDAO authDAO = new SQLAuthDAO();
    static GameDAO gameDAO = new SQLGameDAO();

    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);

    void clear() throws DataAccessException {
        CLEAR_SERVICE.clear();
    }

    RegisterRequest[] setup() {
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterRequest hermioneRequest = new RegisterRequest("hgranger", "spew4ever", "hermione.granger@hogwarts.edu");
        RegisterRequest ronRequest = new RegisterRequest("rweasley", "chudleycannonsRgr8", "ron.weasley@hogwarts.edu");

        RegisterRequest[] requests = new RegisterRequest[3];
        requests[0] = harryRequest;
        requests[1] = hermioneRequest;
        requests[2] = ronRequest;

        return requests;
    }

    @Test
    void testRegisterUsersSuccess() throws AlreadyTakenException, BadRequestException, DataAccessException {
        clear();
        RegisterRequest[] requests = setup();

        REGISTER_SERVICE.register(requests[0]);
        REGISTER_SERVICE.register(requests[1]);
        REGISTER_SERVICE.register(requests[2]);

        assertNotNull(userDAO.getUser("hpotter"));
        assertNotNull(userDAO.getUser("hgranger"));
        assertNotNull(userDAO.getUser("rweasley"));
        assertNull(userDAO.getUser("dmalfoy"));

    }

    @Test
    void testRegisterUsersFailure() throws DataAccessException, BadRequestException, AlreadyTakenException {
        clear();
        RegisterRequest[] requests = setup();

        REGISTER_SERVICE.register(requests[0]);
        REGISTER_SERVICE.register(requests[1]);
        REGISTER_SERVICE.register(requests[2]);

        assertThrows(AlreadyTakenException.class, () -> REGISTER_SERVICE.register(requests[0]));
        assertThrows(AlreadyTakenException.class, () -> REGISTER_SERVICE.register(requests[1]));
        assertThrows(AlreadyTakenException.class, () -> REGISTER_SERVICE.register(requests[2]));

    }

}
