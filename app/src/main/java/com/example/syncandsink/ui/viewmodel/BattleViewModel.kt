package com.example.syncandsink.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.syncandsink.data.local.AppDatabase
import com.example.syncandsink.data.local.GameResultEntity
import com.example.syncandsink.data.session.SessionManager
import com.example.syncandsink.logic.BattleshipBot
import com.example.syncandsink.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class BattleViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).gameDao()
    private val sessionManager = SessionManager.getInstance(application)
    private val bot = BattleshipBot()
    private val bluetoothController: com.example.syncandsink.bluetooth.ConnectionController =
        com.example.syncandsink.DependencyInjection.getConnectionController(application)
    private val soundAndHapticManager = com.example.syncandsink.util.SoundAndHapticManager(application)

    private val _turnState = MutableStateFlow(TurnState.PLAYER_TURN)
    val turnState: StateFlow<TurnState> = _turnState.asStateFlow()

    private val _playerBoard = MutableStateFlow(Board())
    val playerBoard: StateFlow<Board> = _playerBoard.asStateFlow()

    private val _opponentBoard = MutableStateFlow(Board())
    val opponentBoard: StateFlow<Board> = _opponentBoard.asStateFlow()

    private val _navigateToMenu = MutableSharedFlow<Unit>()
    val navigateToMenu: SharedFlow<Unit> = _navigateToMenu.asSharedFlow()

    private val _gameResult = MutableStateFlow<String?>(null)
    val gameResult: StateFlow<String?> = _gameResult.asStateFlow()

    private val _showConnectionError = MutableStateFlow(false)
    val showConnectionError: StateFlow<Boolean> = _showConnectionError.asStateFlow()

    private val _isOpponentReady = MutableStateFlow(false)
    val isOpponentReady: StateFlow<Boolean> = _isOpponentReady.asStateFlow()

    private val _isStormUsed = MutableStateFlow(false)
    val isStormUsed: StateFlow<Boolean> = _isStormUsed.asStateFlow()

    private val _isOpponentStormUsed = MutableStateFlow(false)
    val isOpponentStormUsed: StateFlow<Boolean> = _isOpponentStormUsed.asStateFlow()

    // zabezpieczenie przed dwukrotnym zakończeniem gry (podwójny zapis wyniku w historii)
    private var isGameFinished = false

    fun handleConnectionErrorExit() {
        _showConnectionError.value = false
        bluetoothController.disconnect()
        viewModelScope.launch {
            _navigateToMenu.emit(Unit)
        }
    }

    var gameMode: String = "CPU"
        private set

    init {
        observeBluetoothMessages()
        observeBluetoothConnection()
    }

    fun triggerSuddenStorm() {
        if (_turnState.value != TurnState.GAME_OVER && !_isStormUsed.value) {
            val currentBoard = _playerBoard.value
            val newBoard = bot.shuffleOnlyHealthyShips(currentBoard)
            _playerBoard.value = newBoard
            _isStormUsed.value = true

            if (gameMode == "P2P") {
                val shipsData = serializeShips(newBoard.ships).removePrefix("SHIPS:")
                bluetoothController.sendMessage("STORM:$shipsData")
            }
            soundAndHapticManager.playStormSound()
            soundAndHapticManager.vibrate(true)
        }
    }

    private fun observeBluetoothMessages() {
        viewModelScope.launch {
            bluetoothController.messages.collect { message: String ->
                handleIncomingMessage(message)
            }
        }
    }

    private fun observeBluetoothConnection() {
        viewModelScope.launch {
            bluetoothController.connectionState.collect { state ->
                if (state == com.example.syncandsink.bluetooth.ConnectionState.ERROR_DISCONNECTED && _turnState.value != TurnState.GAME_OVER) {
                    _showConnectionError.value = true
                }
            }
        }
    }

    fun setGameMode(mode: String) {
        gameMode = mode
    }

    fun initializeGame(playerBoard: Board) {
        _playerBoard.value = playerBoard

        if (gameMode == "P2P") {
            // Nie nadpisuj statków przeciwnika, jeśli już dotarły
            if (_opponentBoard.value.ships.isEmpty()) {
                _opponentBoard.value = Board()
            }

            _turnState.value = if (bluetoothController.isServer.value) {
                TurnState.PLAYER_TURN
            } else {
                TurnState.OPPONENT_TURN
            }
            // Synchronizacja statków
            bluetoothController.sendMessage(serializeShips(playerBoard.ships))
        } else {
            _opponentBoard.value = bot.generateRandomBoard()
            _turnState.value = TurnState.PLAYER_TURN
        }
    }

    fun fireAtOpponent(x: Int, y: Int) {
        if (_turnState.value != TurnState.PLAYER_TURN) return

        val currentBoard = _opponentBoard.value
        val currentCell = currentBoard.grid[y][x]

        if (currentCell.status != CellStatus.PUSTA && currentCell.status != CellStatus.STATEK) return

        if (gameMode == "P2P") {
            bluetoothController.sendMessage("FIRE:$x:$y")
            return
        }

        val hasShips = currentBoard.ships.isNotEmpty()
        val isHit = if (hasShips) {
            currentCell.status == CellStatus.STATEK
        } else {
            Random.nextFloat() < 0.2f
        }

        val newStatus = if (isHit) CellStatus.TRAFIONY else CellStatus.PUDLO

        // Dźwięk i wibracje dla strzału gracza (tryb CPU)
        if (isHit) {
            soundAndHapticManager.playHitSound()
            soundAndHapticManager.vibrate(true)
        } else {
            soundAndHapticManager.playMissSound()
            soundAndHapticManager.vibrate(false)
        }

        val updatedBoard = updateBoardWithHit(currentBoard, x, y, newStatus)
        _opponentBoard.value = updatedBoard

        if (!checkWinCondition()) {
            if (newStatus == CellStatus.PUDLO) {
                _turnState.value = TurnState.OPPONENT_TURN
                if (gameMode == "CPU") {
                    viewModelScope.launch {
                        delay(2000)
                        simulateOpponentMove()
                    }
                }
            }
            // Jeśli trafiony, pozostaje PLAYER_TURN
        }
    }

    private fun handleIncomingMessage(message: String) {
        val parts = message.split(":")
        when (parts[0]) {
            "SHIPS" -> handleShipsMessage(message)
            "STORM" -> {
                if (parts.size > 1) {
                    handleOpponentStorm(message.removePrefix("STORM:"))
                }
                _isOpponentStormUsed.value = true
                soundAndHapticManager.playStormSound()
                soundAndHapticManager.vibrate(false)
            }
            "FIRE" -> {
                val x = parts[1].toInt()
                val y = parts[2].toInt()
                processOpponentFire(x, y)
            }
            "RESULT" -> {
                val status = CellStatus.valueOf(parts[1])
                val x = parts[2].toInt()
                val y = parts[3].toInt()
                processFireResult(status, x, y)
            }
            "GAME_OVER" -> {
                val result = parts[1]
                _turnState.value = TurnState.GAME_OVER
                endGame(result == "LOSE") // Jeśli przeciwnik wysłał LOSE, to my wygraliśmy
            }
        }
    }

    private fun processOpponentFire(x: Int, y: Int) {
        val currentBoard = _playerBoard.value
        val cell = currentBoard.grid[y][x]
        val isHit = cell.status == CellStatus.STATEK
        val newStatus = if (isHit) CellStatus.TRAFIONY else CellStatus.PUDLO

        // Dźwięk i wibracje dla strzału przeciwnika
        if (isHit) {
            soundAndHapticManager.playHitSound()
            soundAndHapticManager.vibrate(true)
        } else {
            soundAndHapticManager.playMissSound()
            soundAndHapticManager.vibrate(false)
        }

        val updatedBoard = updateBoardWithHit(currentBoard, x, y, newStatus)
        _playerBoard.value = updatedBoard

        val finalStatus = updatedBoard.grid[y][x].status
        bluetoothController.sendMessage("RESULT:${finalStatus.name}:$x:$y")

        if (checkWinCondition()) {
            bluetoothController.sendMessage("GAME_OVER:LOSE")
        } else {
            if (newStatus == CellStatus.PUDLO) {
                _turnState.value = TurnState.PLAYER_TURN
            }
        }
    }

    private fun processFireResult(status: CellStatus, x: Int, y: Int) {
        val currentBoard = _opponentBoard.value

        // Dźwięk i wibracje dla wyniku naszego strzału (tryb P2P)
        if (status == CellStatus.TRAFIONY || status == CellStatus.ZATOPIONY) {
            soundAndHapticManager.playHitSound()
            soundAndHapticManager.vibrate(true)
        } else {
            soundAndHapticManager.playMissSound()
            soundAndHapticManager.vibrate(false)
        }

        val updatedBoard = updateBoardWithHit(currentBoard, x, y, status)
        _opponentBoard.value = updatedBoard

        if (checkWinCondition()) {
            bluetoothController.sendMessage("GAME_OVER:WIN")
        } else {
            if (status == CellStatus.PUDLO) {
                _turnState.value = TurnState.OPPONENT_TURN
            }
        }
    }

    fun simulateOpponentMove() {
        if (_turnState.value != TurnState.OPPONENT_TURN) return

        val targetCell = bot.makeMove(_playerBoard.value)
        val targetX = targetCell.x
        val targetY = targetCell.y

        val currentBoard = _playerBoard.value
        val actualCell = currentBoard.grid[targetY][targetX]

        val isHit = actualCell.status == CellStatus.STATEK
        val newStatus = if (isHit) CellStatus.TRAFIONY else CellStatus.PUDLO

        // Dźwięk i wibracje dla strzału bota
        if (isHit) {
            soundAndHapticManager.playHitSound()
            soundAndHapticManager.vibrate(true)
        } else {
            soundAndHapticManager.playMissSound()
            soundAndHapticManager.vibrate(false)
        }

        val updatedBoard = updateBoardWithHit(currentBoard, targetX, targetY, newStatus)
        _playerBoard.value = updatedBoard

        if (!checkWinCondition()) {
            if (newStatus == CellStatus.PUDLO) {
                _turnState.value = TurnState.PLAYER_TURN
            } else {
                viewModelScope.launch {
                    delay(2000)
                    simulateOpponentMove()
                }
            }
        }
    }

    private fun updateBoardWithHit(board: Board, x: Int, y: Int, status: CellStatus): Board {
        val newGrid = board.grid.mapIndexed { rowIdx, row ->
            if (rowIdx == y) {
                row.mapIndexed { colIdx, cell ->
                    if (colIdx == x) cell.copy(status = status) else cell
                }
            } else row
        }

        var updatedBoard = board.copy(grid = newGrid)

        if (status == CellStatus.TRAFIONY || status == CellStatus.ZATOPIONY) {
            val ship = updatedBoard.ships.find { s -> s.cells.any { it.x == x && it.y == y } }
            if (ship != null) {
                val isSunk = status == CellStatus.ZATOPIONY || ship.cells.all { c -> updatedBoard.grid[c.y][c.x].status == CellStatus.TRAFIONY }
                if (isSunk) {
                    val finalGrid = updatedBoard.grid.mapIndexed { rowIdx, row ->
                        row.mapIndexed { colIdx, cell ->
                            if (ship.cells.any { it.x == colIdx && it.y == rowIdx }) {
                                cell.copy(status = CellStatus.ZATOPIONY)
                            } else cell
                        }
                    }
                    updatedBoard = updatedBoard.copy(grid = finalGrid)
                }
            }
        }
        return updatedBoard
    }

    private fun serializeShips(ships: List<Ship>): String {
        // Format: SHIPS:x,y,part;x,y,part|x,y,part;x,y,part...
        return "SHIPS:" + ships.joinToString("|") { ship ->
            ship.cells.joinToString(";") { cell ->
                "${cell.x},${cell.y},${cell.shipPart?.name ?: "NONE"}"
            }
        }
    }

    private fun handleShipsMessage(message: String) {
        val shipsData = message.removePrefix("SHIPS:").split("|")
        val parsedShips = mutableListOf<Ship>()
        val newGrid = List(10) { y ->
            List(10) { x ->
                Cell(x, y)
            }
        }.map { row -> row.toMutableList() }

        for (shipStr in shipsData) {
            if (shipStr.isEmpty()) continue
            val cellsData = shipStr.split(";")
            val shipCells = mutableListOf<Cell>()
            for (cellStr in cellsData) {
                val parts = cellStr.split(",")
                if (parts.size == 3) {
                    val x = parts[0].toInt()
                    val y = parts[1].toInt()
                    val partName = parts[2]
                    val part = try { ShipPart.valueOf(partName) } catch (e: Exception) { null }
                    val cell = Cell(x, y, CellStatus.STATEK, part)
                    newGrid[y][x] = cell
                    shipCells.add(cell)
                }
            }
            if (shipCells.isNotEmpty()) {
                val type = ShipType.entries.find { it.size == shipCells.size } ?: ShipType.JEDNOMASZTOWIEC
                parsedShips.add(Ship(shipCells, type))
            }
        }

        _opponentBoard.value = Board(
            grid = newGrid.map { it.toList() },
            ships = parsedShips
        )
        _isOpponentReady.value = true
    }

    private fun handleOpponentStorm(shipsDataRaw: String) {
        val shipsData = shipsDataRaw.split("|")
        val parsedShips = mutableListOf<Ship>()
        val currentOpponentBoard = _opponentBoard.value
        val newGrid = List(10) { y ->
            List(10) { x ->
                val oldCell = currentOpponentBoard.grid[y][x]
                if (oldCell.status == CellStatus.PUDLO || oldCell.status == CellStatus.TRAFIONY || oldCell.status == CellStatus.ZATOPIONY) {
                    oldCell.copy()
                } else {
                    Cell(x, y)
                }
            }
        }.map { row -> row.toMutableList() }

        for (shipStr in shipsData) {
            if (shipStr.isEmpty()) continue
            val cellsData = shipStr.split(";")
            val shipCells = mutableListOf<Cell>()
            for (cellStr in cellsData) {
                val parts = cellStr.split(",")
                if (parts.size == 3) {
                    val x = parts[0].toInt()
                    val y = parts[1].toInt()
                    val partName = parts[2]
                    val part = try { ShipPart.valueOf(partName) } catch (e: Exception) { null }
                    
                    // Jeśli w tym miejscu już jest trafienie/pudło, zachowujemy status, ale aktualizujemy shipPart
                    val currentStatus = newGrid[y][x].status
                    val cell = Cell(x, y, if (currentStatus == CellStatus.PUSTA) CellStatus.STATEK else currentStatus, part)
                    newGrid[y][x] = cell
                    shipCells.add(cell)
                }
            }
            if (shipCells.isNotEmpty()) {
                val type = ShipType.entries.find { it.size == shipCells.size } ?: ShipType.JEDNOMASZTOWIEC
                parsedShips.add(Ship(shipCells, type))
            }
        }

        _opponentBoard.value = Board(
            grid = newGrid.map { it.toList() },
            ships = parsedShips
        )
    }

    private fun checkWinCondition(): Boolean {
        val opponentShips = _opponentBoard.value.ships
        val playerWins = if (opponentShips.isNotEmpty()) {
            opponentShips.all { ship ->
                ship.cells.all { c -> _opponentBoard.value.grid[c.y][c.x].status == CellStatus.ZATOPIONY }
            }
        } else {
            _opponentBoard.value.grid.flatten().count { it.status == CellStatus.TRAFIONY || it.status == CellStatus.ZATOPIONY } >= 20
        }

        if (playerWins) {
            _turnState.value = TurnState.GAME_OVER
            endGame(true)
            return true
        }

        val playerShips = _playerBoard.value.ships
        val opponentWins = if (playerShips.isNotEmpty()) {
            playerShips.all { ship ->
                ship.cells.all { c -> _playerBoard.value.grid[c.y][c.x].status == CellStatus.ZATOPIONY }
            }
        } else {
            _playerBoard.value.grid.flatten().count { it.status == CellStatus.TRAFIONY || it.status == CellStatus.ZATOPIONY } >= 20
        }

        if (opponentWins) {
            _turnState.value = TurnState.GAME_OVER
            endGame(false)
            return true
        }

        return false
    }

    fun endGame(isWin: Boolean) {
        if (isGameFinished) return
        isGameFinished = true
        _gameResult.value = if (isWin) "Zwycięstwo!" else "Porażka!"

        viewModelScope.launch {
            if (gameMode == "P2P") {
                // wyślij wiadomość jeśli to my zainicjowaliśmy koniec lub naturalnie koniec

                // Sprawdźmy czy przeciwnik już o tym wie.
                if (turnState.value != TurnState.GAME_OVER) {
                    bluetoothController.sendMessage(if (isWin) "GAME_OVER:LOSE" else "GAME_OVER:WIN")
                }

                val userId = sessionManager.activeUserIdFlow.first() ?: return@launch

                val result = GameResultEntity(
                    userId = userId,
                    date = System.currentTimeMillis(),
                    opponentName = "Bluetooth Player",
                    result = if (isWin) "win" else "loss",
                    duration = 0
                )
                dao.insertGameResult(result)

                val currentUser = dao.getUserStats(userId).first()
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(
                        wins = if (isWin) currentUser.wins + 1 else currentUser.wins,
                        losses = if (!isWin) currentUser.losses + 1 else currentUser.losses
                    )
                    dao.insertOrUpdateUser(updatedUser)
                }
            }

            delay(2000)
            _navigateToMenu.emit(Unit)
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundAndHapticManager.release()
    }
}
