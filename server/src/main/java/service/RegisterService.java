package service;

import dataaccess.*;
import model.AuthData;
import model.UserData;
import request.RegisterRequest;
import result.RegisterResult;

public class RegisterService {

    private final UserDAO userDAO;
    private final AuthDAO authDAO;

    public RegisterService(UserDAO userDAO, AuthDAO authDAO) {
        this.userDAO = userDAO;
        this.authDAO = authDAO;
    }

    public RegisterResult register(RegisterRequest registerRequest) throws AlreadyTakenException, BadRequestException, DataAccessException {
        try {
            if (registerRequest.username() == null
                    || registerRequest.username().isEmpty()
                    || registerRequest.password() == null
                    || registerRequest.password().isEmpty()
                    || registerRequest.email() == null
                    || registerRequest.email().isEmpty()) {
                throw new BadRequestException("Error: bad request");
            }
            UserData user = userDAO.getUser(registerRequest.username());
            if (user != null) {
                throw new AlreadyTakenException("Error: username already taken");
            }
            userDAO.createUser(registerRequest.username(), registerRequest.password(), registerRequest.email());
            AuthData auth = authDAO.createAuth(registerRequest.username());

            return new RegisterResult(registerRequest.username(), auth.authToken());
        } catch (DataAccessException e) {
            throw new DataAccessException(e.getMessage());
        }
    }

}
