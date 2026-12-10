
/* =========================================
   1. GAME CONFIGURATION
========================================= */

const API_URL = "http://localhost:8080/api";

let gameMode = "twoPlayers";
let humanSymbol = "X";
let computerSymbol = "O";

let gameStarted = false;
let gameOver = false;

let soundEnabled = true;
let musicEnabled = false;

let audioContext = null;
let musicInterval = null;
let musicIndex = 0;

let currentBoard = ["", "", "", "", "", "", "", "", ""];

const winningCombinations = [
    [0, 1, 2],
    [3, 4, 5],
    [6, 7, 8],
    [0, 3, 6],
    [1, 4, 7],
    [2, 5, 8],
    [0, 4, 8],
    [2, 4, 6]
];


/* =========================================
   2. HTML ELEMENTS
========================================= */

const homeScreen = document.getElementById("homeScreen");
const gameScreen = document.getElementById("gameScreen");

const playerXInput = document.getElementById("playerX");
const playerOInput = document.getElementById("playerO");

const gameModeSelect = document.getElementById("gameMode");
const symbolSelect = document.getElementById("symbolSelect");
const difficultySelect = document.getElementById("difficulty");
const themeSelect = document.getElementById("themeSelect");

const startButton = document.getElementById("startButton");
const homeButton = document.getElementById("homeButton");

const restartButton = document.getElementById("restartButton");
const newGameButton = document.getElementById("newGameButton");

const musicButton = document.getElementById("musicButton");
const soundButton = document.getElementById("soundButton");

const gameTheme = document.getElementById("gameTheme");

const cells = document.querySelectorAll(".cell");

const turnStatus = document.getElementById("turnStatus");
const gameMessage = document.getElementById("gameMessage");

const scoreXElement = document.getElementById("scoreX");
const scoreOElement = document.getElementById("scoreO");
const drawScoreElement = document.getElementById("drawScore");

const scoreXName = document.getElementById("scoreXName");
const scoreOName = document.getElementById("scoreOName");

const winnerPopup = document.getElementById("winnerPopup");
const winnerTitle = document.getElementById("winnerTitle");
const winnerMessage = document.getElementById("winnerMessage");

const playAgainButton = document.getElementById("playAgainButton");
const popupHomeButton = document.getElementById("popupHomeButton");


/* =========================================
   3. AUDIO SYSTEM
========================================= */

function getAudioContext() {

    if (!audioContext) {
        const AudioContextClass =
            window.AudioContext || window.webkitAudioContext;

        if (!AudioContextClass) {
            return null;
        }

        audioContext = new AudioContextClass();
    }

    if (audioContext.state === "suspended") {
        audioContext.resume();
    }

    return audioContext;
}


function playTone(frequency = 500, duration = 0.12) {

    if (!soundEnabled) return;

    const context = getAudioContext();

    if (!context) return;

    const oscillator = context.createOscillator();
    const gain = context.createGain();

    oscillator.type = "sine";
    oscillator.frequency.value = frequency;

    gain.gain.setValueAtTime(0.08, context.currentTime);

    gain.gain.exponentialRampToValueAtTime(
        0.001,
        context.currentTime + duration
    );

    oscillator.connect(gain);
    gain.connect(context.destination);

    oscillator.start();
    oscillator.stop(context.currentTime + duration);
}


function startMusic() {

    stopMusic();

    const notes = [
        523.25, 659.25, 783.99, 659.25,
        587.33, 698.46, 880.00, 698.46
    ];

    musicEnabled = true;

    musicInterval = setInterval(() => {

        if (musicEnabled && soundEnabled) {

            playTone(notes[musicIndex % notes.length], 0.25);

            musicIndex++;
        }

    }, 450);
}


function stopMusic() {

    musicEnabled = false;

    if (musicInterval) {
        clearInterval(musicInterval);
        musicInterval = null;
    }
}


/* =========================================
   4. THEME MANAGEMENT
========================================= */

function applyTheme(theme) {

    document.body.setAttribute("data-theme", theme);

    themeSelect.value = theme;
    gameTheme.value = theme;
}


themeSelect.addEventListener("change", () => {

    applyTheme(themeSelect.value);

});


gameTheme.addEventListener("change", () => {

    applyTheme(gameTheme.value);

});


/* =========================================
   5. GAME MODE SETTINGS
========================================= */

gameModeSelect.addEventListener("change", () => {

    gameMode = gameModeSelect.value;

    const computerMode = gameMode === "computer";

    difficultySelect.disabled = !computerMode;
    symbolSelect.disabled = !computerMode;

    playerOInput.disabled = computerMode;

    if (computerMode) {
        playerOInput.value = "Computer";
    } else {
        playerOInput.value = "Player O";
    }

});


/* =========================================
   6. API REQUEST HELPER
========================================= */

async function apiRequest(endpoint, data = null) {

    const options = {};

    if (data !== null) {

        options.method = "POST";

        // text/plain avoids unnecessary browser preflight
        options.headers = {
            "Content-Type": "text/plain;charset=UTF-8"
        };

        options.body = JSON.stringify(data);
    }

    const response = await fetch(API_URL + endpoint, options);

    const result = await response.json();

    if (!response.ok) {
        throw new Error(result.error || "Something went wrong.");
    }

    return result;
}


/* =========================================
   7. START GAME
========================================= */

startButton.addEventListener("click", startGame);


async function startGame() {

    try {

        gameMode = gameModeSelect.value;

        humanSymbol = symbolSelect.value;

        computerSymbol = humanSymbol === "X" ? "O" : "X";

        const nameX = playerXInput.value.trim() || "Player X";
        const nameO = playerOInput.value.trim() || "Player O";

        const computerMode = gameMode === "computer";

        /*
         * Java backend expects the computer's symbol
         * in the symbol property.
         */

        const data = {

            playerX: computerMode && humanSymbol === "O"
                ? "Computer"
                : nameX,

            playerO: computerMode && humanSymbol === "X"
                ? "Computer"
                : nameO,

            mode: gameMode,

            symbol: computerMode ? computerSymbol : "O",

            difficulty: difficultySelect.value

        };

        const result = await apiRequest("/start", data);

        gameStarted = true;
        gameOver = false;

        homeScreen.classList.add("hidden");
        gameScreen.classList.remove("hidden");

        winnerPopup.classList.add("hidden");

        applyTheme(themeSelect.value);

        scoreXName.textContent = data.playerX;
        scoreOName.textContent = data.playerO;

        updateGame(result);

        playTone(650);

    } catch (error) {

        showError(error);

    }

}


/* =========================================
   8. CELL CLICK EVENTS
========================================= */

cells.forEach(cell => {

    cell.addEventListener("click", async () => {

        if (!gameStarted || gameOver) return;

        const position = Number(cell.dataset.index);

        if (currentBoard[position] !== "") return;

        const currentSymbol = getCurrentSymbol();

        if (
            gameMode === "computer" &&
            currentSymbol !== humanSymbol
        ) {
            return;
        }

        try {

            const result = await apiRequest("/move", {
                position: String(position)
            });

            updateGame(result);

        } catch (error) {

            showError(error);

        }

    });

});


/* =========================================
   9. GET CURRENT SYMBOL
========================================= */

function getCurrentSymbol() {

    const text = turnStatus.textContent;

    if (text.includes("(X)")) return "X";
    if (text.includes("(O)")) return "O";

    return "";
}


/* =========================================
   10. UPDATE GAME BOARD
========================================= */

function updateGame(data) {

    currentBoard = data.board;

    gameOver = data.gameOver;

    cells.forEach((cell, index) => {

        const symbol = currentBoard[index];

        cell.textContent = symbol;

        cell.classList.remove(
            "x-mark",
            "o-mark",
            "winning-cell"
        );

        if (symbol === "X") {
            cell.classList.add("x-mark");
        }

        if (symbol === "O") {
            cell.classList.add("o-mark");
        }

        cell.disabled = gameOver || symbol !== "";

    });

    scoreXElement.textContent = data.scoreX;
    scoreOElement.textContent = data.scoreO;
    drawScoreElement.textContent = data.draws;

    updateTurnInformation(data);

    if (gameOver) {

        highlightWinningCells(data.winner);

        showWinner(data);

    }

}


/* =========================================
   11. UPDATE TURN INFORMATION
========================================= */

function updateTurnInformation(data) {

    if (data.gameOver) {

        if (data.draw) {
            turnStatus.textContent = "Game Draw!";
            gameMessage.textContent = "Well played by both players!";
        } else {
            turnStatus.textContent = data.winner + " Wins!";
            gameMessage.textContent = "Congratulations!";
        }

        return;
    }

    const symbol = data.currentPlayer;

    let playerName;

    if (symbol === "X") {
        playerName = data.playerX;
    } else {
        playerName = data.playerO;
    }

    turnStatus.textContent =
        playerName + "'s Turn (" + symbol + ")";

    gameMessage.textContent = "Make your move!";

    if (
        gameMode === "computer" &&
        symbol === computerSymbol
    ) {
        gameMessage.textContent = "Computer is thinking...";
    }

}


/* =========================================
   12. WINNING LINE HIGHLIGHT
========================================= */

function highlightWinningCells(winner) {

    if (!winner) return;

    for (const combination of winningCombinations) {

        const [a, b, c] = combination;

        if (
            currentBoard[a] === winner &&
            currentBoard[b] === winner &&
            currentBoard[c] === winner
        ) {

            cells[a].classList.add("winning-cell");
            cells[b].classList.add("winning-cell");
            cells[c].classList.add("winning-cell");

            break;
        }

    }

}


/* =========================================
   13. WINNER POPUP
========================================= */

function showWinner(data) {

    if (data.draw) {

        winnerTitle.textContent = "It's a Draw!";
        winnerMessage.textContent =
            "Both players played really well!";

        playTone(400, 0.3);

    } else {

        const winnerName =
            data.winner === "X"
                ? data.playerX
                : data.playerO;

        winnerTitle.textContent = winnerName + " Wins!";

        winnerMessage.textContent =
            "Amazing game! You are the champion.";

        playTone(880, 0.4);

    }

    winnerPopup.classList.remove("hidden");

}


/* =========================================
   14. RESTART GAME
========================================= */

restartButton.addEventListener("click", restartGame);

playAgainButton.addEventListener("click", restartGame);


async function restartGame() {

    try {

        const result = await apiRequest("/restart", {});

        winnerPopup.classList.add("hidden");

        gameOver = false;

        updateGame(result);

        playTone(550);

    } catch (error) {

        showError(error);

    }

}


/* =========================================
   15. BACK TO HOME
========================================= */

homeButton.addEventListener("click", goHome);

popupHomeButton.addEventListener("click", goHome);


function goHome() {

    gameStarted = false;

    winnerPopup.classList.add("hidden");

    gameScreen.classList.add("hidden");
    homeScreen.classList.remove("hidden");

}


/* =========================================
   16. NEW GAME
========================================= */

newGameButton.addEventListener("click", () => {

    goHome();

    playTone(500);

});


/* =========================================
   17. MUSIC BUTTON
========================================= */

musicButton.addEventListener("click", () => {

    if (!musicEnabled) {

        startMusic();

        musicButton.textContent = "♫ Music ON";

    } else {

        stopMusic();

        musicButton.textContent = "♫ Music OFF";

    }

});


/* =========================================
   18. SOUND EFFECT BUTTON
========================================= */

soundButton.addEventListener("click", () => {

    soundEnabled = !soundEnabled;

    soundButton.textContent = soundEnabled
        ? "♫ Sound Effects ON"
        : "♫ Sound Effects OFF";

    if (!soundEnabled) {
        stopMusic();
    }

    if (soundEnabled) {
        playTone(650);
    }

});


/* =========================================
   19. ERROR HANDLING
========================================= */

function showError(error) {

    console.error("Game Error:", error);

    alert(
        "Unable to connect to the Java server.\n\n" +
        "Please make sure TicTacToeServer.java is running.\n\n" +
        "Error: " + error.message
    );

}


/* =========================================
   20. INITIAL SETTINGS
========================================= */

difficultySelect.disabled = true;
symbolSelect.disabled = true;

playerOInput.disabled = false;

applyTheme("midnight");

console.log("Tic Tac Toe JavaScript Loaded Successfully!");
