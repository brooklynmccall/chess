package service;

import dataaccess.*;
import model.AuthData;
import model.UserData;
import org.mindrot.jbcrypt.BCrypt;
import service.request.LoginRequest;
import service.result.LoginResult;

public class LoginService {

    private final UserDAO userDAO;
    private final AuthDAO authDAO;

    public LoginService(UserDAO userDAO, AuthDAO authDAO) {
        this.userDAO = userDAO;
        this.authDAO = authDAO;
    }

    public LoginResult login(LoginRequest loginRequest) throws DataAccessException, BadRequestException, UnauthorizedException {
        try{
            if (loginRequest.username().equals("")
                    || loginRequest.username() == null
                    || loginRequest.password().equals("")
                    || loginRequest.password() == null) {
                throw new BadRequestException("Error: bad request");
            }
            UserData user = userDAO.getUser(loginRequest.username());
            if (user == null || !BCrypt.checkpw(loginRequest.password(), user.password())) {
                throw new UnauthorizedException("Error: unauthorized");
            }
            AuthData auth = authDAO.createAuth(user.username());

            return new LoginResult(user.username(), auth.authToken());

        } catch (DataAccessException e) {
            throw new DataAccessException(e.getMessage());
        }

    }
}
