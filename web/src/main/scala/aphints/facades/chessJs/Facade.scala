package aphints.facades.chessJs

import scala.scalajs.js
import scala.scalajs.js.annotation.*
import scala.util.Try

type Square = String
type SAN = String
type PGN = String
type FEN = String
object FEN:
  @js.native @JSImport("chess.js", "DEFAULT_POSITION")
  def start: FEN = js.native

@js.native @JSImport("chess.js", "Chess")
private[chessJs] class InternalChess(initial: FEN, options: ChessOptions) extends js.Object:
  def fen(): FEN = js.native
  def inCheck(): Boolean = js.native
  def isCheckmate(): Boolean = js.native
  def isDraw(): Boolean = js.native
  def isDrawByFiftyMoves(): Boolean = js.native
  def isInsufficientMaterial(): Boolean = js.native
  def isGameOver(): Boolean = js.native
  def isStalemate(): Boolean = js.native
  def isThreefoldRepetition(): Boolean = js.native
  def findPiece(piece: js.Object): js.Array[String] = js.native
  def load(fen: FEN, loadOpts: LoadOptions): Unit = js.native
  def loadPgn(pgn: PGN, loadPgnOpts: LoadPgnOptions): Unit = js.native
  def move(move: String | js.Object): VerboseMove = js.native
  def moveNumber(): Int = js.native
  def moves(opts: js.Object): js.Array[VerboseMove] = js.native
  def history(opts: js.Object): js.Array[VerboseMove] = js.native
  def undo(): VerboseMove | Unit = js.native
  def turn(): String = js.native

final case class Chess(initial: FEN = FEN.start, options: ChessOptions = ChessOptions()):
  val internal = new InternalChess(initial, options)
  private def withVerbose(fields: (String, js.Any)*) = js.Dynamic.literal((fields :+ "verbose" -> true)*)
  def fen: FEN = internal.fen()
  def inCheck: Boolean = internal.inCheck()
  def isCheckmate: Boolean = internal.isCheckmate()
  def isDraw: Boolean = internal.isDraw()
  def isDrawByFiftyMoves: Boolean = internal.isDrawByFiftyMoves()
  def isInsufficientMaterial: Boolean = internal.isInsufficientMaterial()
  def isGameOver: Boolean = internal.isGameOver()
  def isStalemate: Boolean = internal.isStalemate()
  def isThreefoldRepetition: Boolean = internal.isThreefoldRepetition()
  def findPiece(typ: String, color: String): List[String] = internal.findPiece(js.Dynamic.literal("type" -> typ, "color" -> color)).toList
  def load(fen: FEN, loadOpts: LoadOptions = LoadOptions()): Unit = internal.load(fen, loadOpts)
  def loadPgn(pgn: PGN, loadPgnOpts: LoadPgnOptions = LoadPgnOptions()): Unit = internal.loadPgn(pgn, loadPgnOpts)
  def move(move: SAN | String): Option[VerboseMove] = Try(internal.move(move)).toOption
  def move(move: Move): Option[VerboseMove] = Try(internal.move(move)).toOption
  def moveNumber: Int = internal.moveNumber()
  def movesForSquare(square: Square): List[VerboseMove] = internal.moves(withVerbose("square" -> square)).toList
  def movesForPieceType(piece: String): List[VerboseMove] = internal.moves(withVerbose("piece" -> piece)).toList
  def possibleMoves(): List[VerboseMove] = internal.moves(withVerbose()).toList
  def history: List[VerboseMove] = internal.history(withVerbose()).toList
  def undo(): Option[VerboseMove] =
    val res = internal.undo()
    if res == () then None else Some(res.asInstanceOf[VerboseMove])
  def turn: String = internal.turn()

final class ChessOptions(
  val skipValidation: Boolean = false
) extends js.Object

final class LoadOptions(
  val skipValidation: Boolean = false,
  val preserveHeaders: Boolean = false
) extends js.Object

final class LoadPgnOptions(
  val newlineChar: String = "\r?\n",
  val strict: Boolean = false
) extends js.Object

final class Move(
  val from: Square,
  val to: Square,
  val promotion: String | Unit = ""
) extends js.Object

extension (m: Move)
  def tuple: (Square, Square, String | Unit) = (m.from, m.to, m.promotion)

object Move:
  def apply(from: Square, to: Square, promotion: String | Unit): Move = new Move(from, to, promotion)

final class VerboseMove(
  val color: String,
  val from: Square,
  val to: Square,
  val piece: String,
  val promotion: String | Unit,
  @JSName("san") val SAN: SAN
) extends js.Object

extension (m: VerboseMove)
  def move: Move = Move(m.from, m.to, m.promotion)
