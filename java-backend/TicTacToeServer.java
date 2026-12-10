

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class TicTacToeServer {

    private static GameLogic game = new GameLogic();

    private static String playerX = "Player X";
    private static String playerO = "Player O";

    private static boolean computerMode = false;
    private static String computerSymbol = "O";
    private static String difficulty = "Easy";

    private static int scoreX = 0;
    private static int scoreO = 0;
    private static int draws = 0;

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        server.createContext("/api/state", new StateHandler());
        server.createContext("/api/start", new StartHandler());
        server.createContext("/api/move", new MoveHandler());
        server.createContext("/api/restart", new RestartHandler());

        server.setExecutor(Executors.newCachedThreadPool());

        server.start();

        System.out.println("================================");
        System.out.println("TIC TAC TOE SERVER STARTED");
        System.out.println("Open: http://localhost:8080");
        System.out.println("================================");
    }

    // Start a new game
    static class StartHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            if (!exchange.getRequestMethod().equals("POST")) {
                sendResponse(exchange, 405,
                    "{\"error\":\"POST required\"}");
                return;
            }

            String body = readBody(exchange);

            playerX = getValue(body, "playerX", "Player X");
            playerO = getValue(body, "playerO", "Player O");

            String mode = getValue(body, "mode", "twoPlayers");

            computerMode = mode.equals("computer");

            computerSymbol = getValue(body, "symbol", "O");
            difficulty = getValue(body, "difficulty", "Easy");

            

            game.resetGame();

            if (computerMode && computerSymbol.equals("X")) {
                game.computerMove(difficulty, computerSymbol);
            }

            sendResponse(exchange, 200, getGameJson());
        }
    }

    // Make a player move
    static class MoveHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            if (!exchange.getRequestMethod().equals("POST")) {
                sendResponse(exchange, 405,
                    "{\"error\":\"POST required\"}");
                return;
            }

            String body = readBody(exchange);

            try {

                int position = Integer.parseInt(
                    getValue(body, "position", "-1")
                );

                String current = game.getCurrentPlayer();

if (computerMode && game.getCurrentPlayer().equals(computerSymbol)) {
    sendResponse(exchange, 400, "{\"error\":\"Wait for computer's turn.\"}");
    return;
}


                boolean validMove = game.makeMove(position);

                if (!validMove) {
                    sendResponse(exchange, 400,
                        "{\"error\":\"Invalid move\"}");
                    return;
                }

                if (game.isGameOver()) {
                    updateScore();
                }

                if (computerMode && !game.isGameOver()) {

                    game.computerMove(
                        difficulty,
                        computerSymbol
                    );

                    if (game.isGameOver()) {
                        updateScore();
                    }
                }

                sendResponse(exchange, 200, getGameJson());

            } catch (NumberFormatException exception) {

                sendResponse(exchange, 400,
                    "{\"error\":\"Invalid position\"}");
            }
        }
    }

    // Get current game state
    static class StateHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            sendResponse(exchange, 200, getGameJson());
        }
    }

    // Restart game
    static class RestartHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            game.resetGame();

            if (computerMode && computerSymbol.equals("X")) {
                game.computerMove(difficulty, computerSymbol);
            }

            sendResponse(exchange, 200, getGameJson());
        }
    }

    // Update scores after game finishes
    private static void updateScore() {

        if (game.isDraw()) {
            draws++;
        } else if (game.getWinner().equals("X")) {
            scoreX++;
        } else if (game.getWinner().equals("O")) {
            scoreO++;
        }
    }

    // Generate JSON response
    private static String getGameJson() {

        StringBuilder json = new StringBuilder();

        json.append("{");

        json.append("\"board\":[");

        String[] board = game.getBoard();

        for (int i = 0; i < board.length; i++) {

            json.append("\"").append(board[i]).append("\"");

            if (i < board.length - 1) {
                json.append(",");
            }
        }

        json.append("],");

        json.append("\"currentPlayer\":\"")
            .append(game.getCurrentPlayer())
            .append("\",");

        json.append("\"winner\":\"")
            .append(game.getWinner())
            .append("\",");

        json.append("\"gameOver\":")
            .append(game.isGameOver())
            .append(",");

        json.append("\"draw\":")
            .append(game.isDraw())
            .append(",");

        json.append("\"playerX\":\"")
            .append(escapeJson(playerX))
            .append("\",");

        json.append("\"playerO\":\"")
            .append(escapeJson(playerO))
            .append("\",");

        json.append("\"scoreX\":").append(scoreX).append(",");
        json.append("\"scoreO\":").append(scoreO).append(",");
        json.append("\"draws\":").append(draws);

        json.append("}");

        return json.toString();
    }

    // Read request body
    private static String readBody(HttpExchange exchange)
            throws IOException {

        try (InputStream input = exchange.getRequestBody()) {
            return new String(
                input.readAllBytes(),
                StandardCharsets.UTF_8
            );
        }
    }

    // Read a simple JSON string property
    private static String getValue(
            String json, String key, String defaultValue) {

        String search = "\"" + key + "\"";

        int keyIndex = json.indexOf(search);

        if (keyIndex == -1) {
            return defaultValue;
        }

        int colon = json.indexOf(":", keyIndex);

        if (colon == -1) {
            return defaultValue;
        }

        int firstQuote = json.indexOf("\"", colon + 1);

        if (firstQuote == -1) {
            return defaultValue;
        }

        int secondQuote = json.indexOf("\"", firstQuote + 1);

        if (secondQuote == -1) {
            return defaultValue;
        }

        return json.substring(firstQuote + 1, secondQuote);
    }

    // Escape special characters in JSON
    private static String escapeJson(String value) {

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }

    // Send HTTP response
    private static void sendResponse(
            HttpExchange exchange,
            int status,
            String response) throws IOException {

        byte[] data = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type",
            "application/json; charset=UTF-8"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        exchange.sendResponseHeaders(status, data.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }
}
