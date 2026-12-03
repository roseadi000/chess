package client;

import chess.ChessPiece;
import chess.ChessPosition;
import exceptions.FieldEmptyException;
import exceptions.InvalidInputException;

import java.util.Locale;

public class CommandParser {

    public enum InputCommands {
        HELP,
        REGISTER,
        LOGIN,
        LOGOUT,
        LIST,
        CREATE,
        JOIN,
        OBSERVE,
        QUIT,
        REDRAW_CHESS_BOARD,
        LEAVE,
        MAKE_MOVE,
        RESIGN,
        HIGHLIGHT_LEGAL_MOVE
    }

    public  InputCommands evalInput(String[] input) throws FieldEmptyException, InvalidInputException {
        String command = input[0].toLowerCase();
        if(input.length == 0){
            throw new FieldEmptyException("Please enter a command. Type 'help' for list of commands");
        }
        if(input[0].equals("help")){
            return InputCommands.HELP;
        }
        else if (command.equals("register")) {
            if (input.length >= 4) {
                return InputCommands.REGISTER;
            }
            else{
                throw new FieldEmptyException("Error: Please enter a username, password, and email");
            }
        }
        else if(command.equals("login")){
            if(input.length >= 3){
                return InputCommands.LOGIN;
            }
            else{
                throw new FieldEmptyException("Please enter a username and password");
            }
        }
        else if(command.equals("logout")){
            return InputCommands.LOGOUT;
        }
        else if(command.equals("list")){
            return InputCommands.LIST;
        }
        else if(command.equals("create")){
            if(input.length >= 2) {
                return InputCommands.CREATE;
            }
            else{
                throw new FieldEmptyException("Please enter a game name");
            }
        }
        else if(command.equals("join")){
            if(input.length >= 3) {
                return InputCommands.JOIN;
            }
            else{
                throw new FieldEmptyException("Please enter a game number and WHITE or BLACK");
            }
        }
        else if(command.equals("observe")){
            if(input.length >= 2) {
                return InputCommands.OBSERVE;
            }
            else{
                throw new FieldEmptyException("Please enter a game number");
            }
        }
        else if(command.equals("quit")){
            return InputCommands.QUIT;
        }
        else if(command.equals("redraw")){
            return InputCommands.REDRAW_CHESS_BOARD;
        }
        else if(command.equals("leave")){
            return InputCommands.LEAVE;
        }
        else if(command.equals("make_move")){
            if(input.length >= 3){
                return InputCommands.MAKE_MOVE;
            }
            else{
                throw new FieldEmptyException("Please enter a move <start position? <end position>");
            }
        }
        else if(command.equals("resign")){
            return InputCommands.RESIGN;
        }
        else if(command.equals("highlight")){
            if(input.length >= 2){
                return InputCommands.HIGHLIGHT_LEGAL_MOVE;
            }
            else{
                throw new FieldEmptyException("Please enter a piece's position");
            }
        }
        else{
            throw new InvalidInputException("Please enter a valid command. Use 'help' to see commands");
        }
    }

    public ChessPosition evalChessPosition(String piece) throws InvalidInputException {
        char row = piece.charAt(1);
        char col = piece.charAt(0);
        int rowPos;
        int colPos;

        if(row == '1'){
            rowPos = 1;
        }
        else if(row == '2'){
            rowPos = 2;
        }
        else if(row == '3'){
            rowPos = 3;
        }
        else if(row == '4'){
            rowPos = 4;
        }
        else if(row == '5'){
            rowPos = 5;
        }
        else if(row == '6'){
            rowPos = 6;
        }
        else if(row == '7'){
            rowPos = 7;
        }
        else if(row == '8'){
            rowPos = 8;
        }
        else{
            throw new InvalidInputException("Please enter a valid chess position");
        }

        if(col == 'a'){
            colPos = 1;
        }
        else if(col == 'b'){
            colPos = 2;
        }
        else if(col == 'c'){
            colPos = 3;
        }
        else if(col == 'd'){
            colPos = 4;
        }
        else if(col == 'e'){
            colPos = 5;
        }
        else if(col == 'f'){
            colPos = 6;
        }
        else if(col == 'g'){
            colPos = 7;
        }
        else if(col == 'h'){
            colPos = 8;
        }
        else{
            throw new InvalidInputException("Please enter a valid chess position");
        }

        return new ChessPosition(rowPos, colPos);
    }

    public ChessPiece.PieceType getChessPiece(String piece) throws InvalidInputException {
        piece = piece.toLowerCase();

        if(piece.equals("bishop")) {
            return ChessPiece.PieceType.BISHOP;
        }
        else if(piece.equals("king")) {
            return ChessPiece.PieceType.KING;
        }
        else if(piece.equals("knight")){
            return ChessPiece.PieceType.KNIGHT;
        }
        else if(piece.equals("pawn")){
            return ChessPiece.PieceType.PAWN;
        }
        else if(piece.equals("queen")) {
            return ChessPiece.PieceType.QUEEN;
        }
        else if(piece.equals("rook")){
            return ChessPiece.PieceType.ROOK;
        }
        else if(piece.equals("null")) {
            return null;
        }
        else{
            throw new InvalidInputException("Not a valid piece");
        }
    }

    public boolean evalConfirmation(String answer) throws InvalidInputException {
        if(answer.toLowerCase().equals("yes")){
            return true;
        }
        else if(answer.toLowerCase().equals("no")){
            return false;
        }
        else{
            throw new InvalidInputException("Please answer with 'yes' or 'no'");
        }
    }
}
