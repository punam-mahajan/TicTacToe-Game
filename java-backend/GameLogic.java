
import java.util.ArrayList;
import java.util.Random;

public class GameLogic {

    private String[] board;
    private String currentPlayer;
    private String winner;
    private boolean gameOver;

    private final int[][] winningCombinations = {
        {0, 1, 2},
        {3, 4, 5},
        {6, 7, 8},
        {0, 3, 6},
        {1, 4, 7},
        {2, 5, 8},
        {0, 4, 8},
        {2, 4, 6}
    };

    public GameLogic() {
        resetGame();
    }

    // Reset the complete game
    public void resetGame() {
        board = new String[9];

        for (int i = 0; i < 9; i++) {
            board[i] = "";
        }

        currentPlayer = "X";
        winner = "";
        gameOver = false;
    }

    // Make a player's move
    public boolean makeMove(int position) {

        if (gameOver) {
            return false;
        }

        if (position < 0 || position > 8) {
            return false;
        }

        if (!board[position].isEmpty()) {
            return false;
        }

        board[position] = currentPlayer;

        checkGameStatus();

        if (!gameOver) {
            switchPlayer();
        }

        return true;
    }

    // Switch between X and O
    private void switchPlayer() {
        currentPlayer = currentPlayer.equals("X") ? "O" : "X";
    }

    // Check winner and draw
    private void checkGameStatus() {

        for (int[] combination : winningCombinations) {

            String a = board[combination[0]];
            String b = board[combination[1]];
            String c = board[combination[2]];

            if (!a.isEmpty() && a.equals(b) && b.equals(c)) {
                winner = a;
                gameOver = true;
                return;
            }
        }

        if (isBoardFull()) {
            gameOver = true;
        }
    }

    // Check whether board is full
    public boolean isBoardFull() {

        for (String cell : board) {
            if (cell.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    // Computer move
    public boolean computerMove(String difficulty, String computerSymbol) {

        if (gameOver || !currentPlayer.equals(computerSymbol)) {
            return false;
        }

        int position;

        if (difficulty.equalsIgnoreCase("Easy")) {
            position = getRandomMove();

        } else if (difficulty.equalsIgnoreCase("Medium")) {

            position = findWinningMove(computerSymbol);

            if (position == -1) {
                String humanSymbol =
                    computerSymbol.equals("X") ? "O" : "X";

                position = findWinningMove(humanSymbol);
            }

            if (position == -1) {
                position = getRandomMove();
            }

        } else {
            position = getBestMove(computerSymbol);
        }

        return position != -1 && makeMove(position);
    }

    // Find a random empty cell
    private int getRandomMove() {

        ArrayList<Integer> emptyCells = new ArrayList<>();

        for (int i = 0; i < 9; i++) {
            if (board[i].isEmpty()) {
                emptyCells.add(i);
            }
        }

        if (emptyCells.isEmpty()) {
            return -1;
        }

        Random random = new Random();

        return emptyCells.get(random.nextInt(emptyCells.size()));
    }

    // Find a move that can win or block the opponent
    private int findWinningMove(String symbol) {

        for (int i = 0; i < 9; i++) {

            if (board[i].isEmpty()) {

                board[i] = symbol;

                boolean wins = checkWinnerFor(symbol);

                board[i] = "";

                if (wins) {
                    return i;
                }
            }
        }

        return -1;
    }

    // Check winner for a particular symbol
    private boolean checkWinnerFor(String symbol) {

        for (int[] combination : winningCombinations) {

            if (board[combination[0]].equals(symbol)
                    && board[combination[1]].equals(symbol)
                    && board[combination[2]].equals(symbol)) {

                return true;
            }
        }

        return false;
    }

    // Best move using Minimax algorithm
    private int getBestMove(String computerSymbol) {

        int bestScore = Integer.MIN_VALUE;
        int bestPosition = -1;

        for (int i = 0; i < 9; i++) {

            if (board[i].isEmpty()) {

                board[i] = computerSymbol;

                int score = minimax(
                    false,
                    computerSymbol,
                    0
                );

                board[i] = "";

                if (score > bestScore) {
                    bestScore = score;
                    bestPosition = i;
                }
            }
        }

        return bestPosition;
    }

    // Minimax algorithm
    private int minimax(
            boolean maximizing,
            String computerSymbol,
            int depth) {

        String humanSymbol =
            computerSymbol.equals("X") ? "O" : "X";

        if (checkWinnerFor(computerSymbol)) {
            return 10 - depth;
        }

        if (checkWinnerFor(humanSymbol)) {
            return depth - 10;
        }

        if (isBoardFull()) {
            return 0;
        }

        if (maximizing) {

            int bestScore = Integer.MIN_VALUE;

            for (int i = 0; i < 9; i++) {

                if (board[i].isEmpty()) {

                    board[i] = computerSymbol;

                    int score = minimax(
                        false,
                        computerSymbol,
                        depth + 1
                    );

                    board[i] = "";

                    bestScore = Math.max(bestScore, score);
                }
            }

            return bestScore;

        } else {

            int bestScore = Integer.MAX_VALUE;

            for (int i = 0; i < 9; i++) {

                if (board[i].isEmpty()) {

                    board[i] = humanSymbol;

                    int score = minimax(
                        true,
                        computerSymbol,
                        depth + 1
                    );

                    board[i] = "";

                    bestScore = Math.min(bestScore, score);
                }
            }

            return bestScore;
        }
    }

    // Get board
    public String[] getBoard() {
        return board.clone();
    }

    // Get current player
    public String getCurrentPlayer() {
        return currentPlayer;
    }

    // Get winner
    public String getWinner() {
        return winner;
    }

    // Get game status
    public boolean isGameOver() {
        return gameOver;
    }

    // Get draw status
    public boolean isDraw() {
        return gameOver && winner.isEmpty();
    }
}
