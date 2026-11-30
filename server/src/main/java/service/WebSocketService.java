package service;

import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.InvalidAuthException;
import model.AuthData;

import java.sql.SQLException;

public class WebSocketService {

    private DataAccess da;
    public WebSocketService(DataAccess da) {
        this.da = da;
    }

    public String getUser(String authToken) throws SQLException, DataAccessException, InvalidAuthException {
        AuthData auth = da.getAuth(authToken);

        if (auth != null) {
            return auth.username();
        }
        else {
            throw new InvalidAuthException("Error: Invalid auth. Please login in");
        }
    }
}
