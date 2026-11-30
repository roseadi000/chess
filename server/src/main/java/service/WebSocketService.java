package service;

import chess.ChessGame;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.InvalidAuthException;
import exceptions.GameNotFoundException;
import model.AuthData;
import model.GameData;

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
            throw new InvalidAuthException("Error: Invalid auth. Please login");
        }
    }

    public ChessGame getGame(String authToken, int gameID) throws SQLException, DataAccessException, GameNotFoundException, InvalidAuthException {
        GameData gameData = da.getGame(gameID);
        AuthData authData = da.getAuth(authToken);

        if(authData != null) {
            if (gameData != null) {
                return gameData.game();
            }
            else {
                throw new GameNotFoundException("Error: Couldn't find game. Please try a different game");
            }
        }
        else {
            throw new InvalidAuthException("Error: Invalid auth. Please login");
        }
    }
}
