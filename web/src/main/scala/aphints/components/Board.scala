package aphints.components

import scala.scalajs.js.JSConverters.*
import org.scalajs.dom
import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.{*, given}

import aphints.facades.cmChessboard.{FEN as _, Move as BoardMove, *}
import aphints.facades.chessJs.{Move as LogicMove, *}

final case class Board(playerMove: WriteBus[VerboseMove], orientation: String = "w", initialPosition: FEN = FEN.start):
  private val game = new Chess(initialPosition)
  private val boardEl = div()
  private val board = Chessboard(
    boardEl.ref,
    new ChessboardOptions(
      position = game.fen,
      orientation = orientation,
      assetsCache = false,
      style = ChessboardStyle(
        cssClass = Option(dom.window.localStorage.getItem("boardStyle")).getOrElse("default"),
        showCoordinates = dom.window.localStorage.getItem("showCoordinates") != "false",
        borderType = if dom.window.localStorage.getItem("border") == "frame" then BorderType.frame else BorderType.none,
        pieces = ChessboardPieces(file = Option(dom.window.localStorage.getItem("pieces")).map {
          case "staunty" => PieceSprites.staunty
          case "alfarishy" => PieceSprites.alfarishy
          case "alpha" => PieceSprites.alpha
          case "ansuz" => PieceSprites.ansuz
          case "caliente" => PieceSprites.caliente
          case "cardinal" => PieceSprites.cardinal
          case "libra" => PieceSprites.libra
          case "xkcd" => PieceSprites.xkcd
          case _ => PieceSprites.standard
        }.getOrElse(PieceSprites.standard))
      ),
      extensions = List(
        ChessboardExtension(Arrows, ArrowsOptions()),
        ChessboardExtension(Markers, MarkersOptions(autoMarkers = MarkerType.square)),
        ChessboardExtension(RightClickAnnotator),
        ChessboardExtension(PromotionDialog)
      ).toJSArray
    )
  )

  def markCheck() =
    removeMarkers(MarkerType.circleDangerFilled)
    if game.inCheck then
      import MarkerExtension.*
      board.addMarker(MarkerType.circleDangerFilled, game.findPiece("k", game.turn).head)
  def enableInput()(using ExecutionContext) = board.enableMoveInput(moveHandler, game.turn)
  def playerMoved(pMove: VerboseMove) =
    markCheck()
    playerMove.onNext(pMove)
  def isCheckmate = game.isCheckmate
  def arrow(typ: ArrowType, from: Square, to: Square) =
    import ArrowExtension.*
    board.addArrow(typ, from, to)
  def marker(typ: MarkerType, square: Square) =
    import MarkerExtension.*
    removeMarkers(typ)
    board.addMarker(typ, square)
  def removeMarkers(typ: MarkerType) =
    import MarkerExtension.*
    board.removeMarkersByType(typ)
  def move(move: SAN | String) =
    game.move(move)
    markCheck()
    board.setPosition(game.fen, true)
  def undo() =
    game.undo()
    markCheck()
    board.setPosition(game.fen, true)

  def moveHandler(using ExecutionContext): MoveInputEvent => Boolean | Unit = { ev =>
    if ev.`type` == InputEventType.moveInputStarted then
      if board.hasExtension(Markers) then
        import MarkerExtension.*
        board.removeLegalMovesMarkers()
        val moves = game.movesForSquare(ev.squareFrom).map { m =>
          BoardMove.apply.tupled(m.move.tuple)
        }
        board.addLegalMovesMarkers(moves)
        moves.length > 0
      else true
    else if ev.`type` == InputEventType.validateMoveInput then
      val move = LogicMove(ev.squareFrom, ev.squareTo, ev.promotion)
      val result = game.move(move)
      markCheck()
      if result.isDefined then
        board.onMoveInputComplete { _ =>
          board.setPosition(game.fen, true).map(_ => playerMoved(result.get))
        }
        true
      else
        // promotion?
        game.movesForSquare(ev.squareFrom).find(m => m.promotion != null && m.promotion != "" && m.to == ev.squareTo).map { move =>
          if (board.hasExtension(PromotionDialog)) then
            import PromotionDialogExtension.*
            board.showPromotionDialog(ev.squareTo, game.turn) { result =>
              if result.`type` == PromotionDialogResultType.pieceSelected then
                val pMove = game.move(LogicMove(ev.squareFrom, ev.squareTo, result.piece.charAt(1).toString()))
                markCheck()
                board.setPosition(game.fen, true)
                pMove.map(playerMoved)
              else // cancelled
                board.enableMoveInput(moveHandler, game.turn)
                board.setPosition(game.fen, true)
            }
            true
          else
            val pMove = game.move(LogicMove(ev.squareFrom, ev.squareTo, "q"))
            markCheck()
            board.setPosition(game.fen, true)
            pMove.map(playerMoved)
            true
        }.orUndefined
    else if ev.`type` == InputEventType.moveInputFinished then
      if board.hasExtension(Markers) then
        import MarkerExtension.*
        board.removeLegalMovesMarkers()
      if ev.legalMove == true then
        board.disableMoveInput()
      true
    else ()
  }

  def render: Element = boardEl
