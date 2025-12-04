package aphints.components

import com.raquo.laminar.api.L.{*, given}
import org.scalajs.dom
import animus._
import aphints.models.ChessPuzzle
import aphints.facades.cmChessboard.{ArrowType, CustomMarkerType}
import aphints.facades.chessJs.VerboseMove
import scala.concurrent.ExecutionContext

def ChessPuzzleComponent(
  puzzle: ChessPuzzle,
  allowHints: Boolean,
  initialLives: Int,
  availableHints: Signal[Int],
  resultBus: WriteBus[Option[ChessPuzzle.Result]]
)(using ExecutionContext) =
  val playerMoves = EventBus[VerboseMove]()
  val board = new Board(playerMoves.writer, puzzle.playerColor, puzzle.initialPosition)
  val usedHints = Var(false)
  val lives = Var(initialLives)
  val expectedMove = Var(1)
  val showUndoButton = Var(false)
  val $hearts = lives.signal.map(lives => (List.fill(lives)("♥️") ++ List.fill(initialLives - lives)("💀")).zipWithIndex)

  def emitResult(result: ChessPuzzle.Result) =
    println(s"puzzle id: ${puzzle.id}")
    dom.window.setTimeout({() => resultBus.onNext(Some(result))}, 500)
  def onPlayerMoved(move: VerboseMove) =
    val i = expectedMove.now()
    puzzle.moves.lift(i).map { expected =>
      if s"${move.from}${move.to}${move.promotion.getOrElse("")}" == expected || board.isCheckmate then
        puzzle.moves.lift(i + 1) match
          case Some(move) if !board.isCheckmate =>
            makeMove(move)
            expectedMove.update(_ + 2)
          case _ =>
            emitResult(ChessPuzzle.Result(solved = true, usedHints = usedHints.now(), hadErrors = lives.now() != initialLives))
      else
        val l = lives.now()
        if l > 0 then
          lives.update(_ - 1)
          if l - 1 == 0 then
            board.arrow(ArrowType.danger, expected.take(2), expected.drop(2).take(2))
            emitResult(ChessPuzzle.Result(solved = false, usedHints = usedHints.now(), hadErrors = true))
        board.marker(CustomMarkerType.squareDanger, move.to)
        showUndoButton.update(_ => true)
    }

  def makeMove(move: String) =
    dom.window.setTimeout({() =>
      board.removeMarkers(CustomMarkerType.squarePrimary)
      board.move(move).map(_ => board.enableInput())
    }, 100)

  puzzle.moves.lift(0).map(makeMove)

  onMountInsert { ctx =>
    playerMoves.stream.foreach(onPlayerMoved)(using ctx.owner)
    div(
      className := "puzzle",
      div(
        className := "board",
        board.render
      ),
      div(
        className := "board-companion",
        span(
          className := "available-hints",
          span(b("Unhinted:")),
          children <-- availableHints.splitOneTransition(identity) { (_, n, _, t) =>
            div(
              className := s"hints-left hints-left-$n",
              n,
              t.height
            )
          }.map(_.reverse)
        ),
        if initialLives < 1 then span() else
          span(
            className := "lives",
            span(b("Lives:")),
            span(
              className := "heart-container",
              children <-- $hearts.splitTransition(identity) {
                case (_, (char, _), _, transition) =>
                  span(
                    char,
                    display.inlineFlex,
                    transition.width
                  )
              }
            )
          ),
        span(className := "spacer"),
        child <-- showUndoButton.signal.map { showUndo =>
          if showUndo then
            button(
              typ := "button",
              className := "btn-undo",
              b("Undo"),
              onClick --> { _ =>
                board.undo().map { _ => 
                  board.removeMarkers(CustomMarkerType.squareDanger)
                  showUndoButton.update(_ => false)
                  board.enableInput()
                }
              }
            )
          else if allowHints then
            button(
              typ := "button",
              className := "btn-hint",
              b("Hint"),
              onClick --> { _ =>
                puzzle.moves.lift(expectedMove.now()).map { move =>
                  val square = move.take(2)
                  board.marker(CustomMarkerType.squarePrimary, square)
                }
                usedHints.update(_ => true)
              }
            )
          else div()
        }
      )
    )
  }
