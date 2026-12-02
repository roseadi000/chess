package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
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

    public GameData getGame(String authToken, int gameID) throws SQLException, DataAccessException, GameNotFoundException, InvalidAuthException {
        GameData gameData = da.getGame(gameID);
        AuthData authData = da.getAuth(authToken);

        if(authData != null) {
            if (gameData != null) {
                return gameData;
            }
            else {
                throw new GameNotFoundException("Error: Couldn't find game. Please try a different game");
            }
        }
        else {
            throw new InvalidAuthException("Error: Invalid auth. Please login");
        }
    }

    public void leaveGame(int gameID, String username) throws SQLException, DataAccessException {
        GameData gameData = da.getGame(gameID);
        GameData updatedGameData = null;

        if(gameData.whiteUsername() != null) {
            if (gameData.whiteUsername().equals(username)) {
                updatedGameData = new GameData(gameID, null, gameData.blackUsername(), gameData.gameName(),
                        gameData.game());
            }
        }
        if(gameData.blackUsername() != null) {
            if (gameData.blackUsername().equals(username)) {
                updatedGameData = new GameData(gameID, gameData.whiteUsername(), null, gameData.gameName(),
                        gameData.game());
            }
        }
        if(updatedGameData == null){
            return;
        }

        da.updateGame(updatedGameData);
    }

    public void makeMove(int gameID, ChessMove move) throws SQLException, DataAccessException, InvalidMoveException {
        GameData gameData = da.getGame(gameID);
        ChessGame game = gameData.game();
        GameData updatedGame;

        try {
            game.makeMove(move);
            updatedGame = new GameData(gameID, gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName(), game);
            da.updateGame(updatedGame);
        } catch (InvalidMoveException e) {
            throw new InvalidMoveException(e.getMessage());
        }

    }

    public void completeGame(int gameID) throws SQLException, DataAccessException {
        GameData gameData = da.getGame(gameID);

        gameData.game().setIsOver(true);
        GameData updatedGameData = new GameData(gameID, gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName(), gameData.game());
        da.updateGame(updatedGameData);
    }
}
