package aphints.views

import org.scalajs.dom
import com.raquo.laminar.api.L.{*, given}
import aphints.views.ViewF
import aphints.components.{ChessPuzzleComponent, Overlay, OverlayType, Loader}
import aphints.fetch.{FetchClient, Request, Method}
import aphints.models.ChessPuzzle
import aphints.Router
import aphints.facades.archipelagoJs.{APClient, SocketEvent, Item, ItemEvent, HintStatus}
import io.circe.parser.decode
import scala.util.Random
import scala.concurrent.ExecutionContext
import com.raquo.airstream.web.WebStorageVar
import scala.concurrent.Promise

final case class ChessPuzzleView(client: APClient, initItems: List[Item])(using ExecutionContext) extends ViewF[ChessPuzzle]:
  val result = EventBus[Option[ChessPuzzle.Result]]()
  val items = Var(initItems)
  var playerElo = Option(dom.window.localStorage.getItem("playersPuzzleElo")).flatMap(_.toIntOption).getOrElse(1500)
  var expectedDiscconnect = false

  client.socket.on[SocketEvent.ReceivedItems]("receivedItems", { ev =>
    val locs = ev.items.map(_.location)
    items.update(_.filter(item => !locs.contains(item.locationId)))
  })

  client.items.on[ItemEvent.Hint]("hintReceived", { ev =>
    items.update(_.filter(item => item.locationId != ev.item.locationId))
  })

  client.socket.on("disconnected", _ => if (!expectedDiscconnect) dom.window.alert("Disconnected..."))

  override def title = "Chess Puzzle"
  def getNewPuzzle() =
    val window = 50
    val min = Math.min(3000, playerElo - window)
    val max = Math.max(400, playerElo + window)
    FetchClient.expect[ChessPuzzle](Request(Method.GET, s"/api/chessPuzzle/randomWithRating/$min/$max"))

  def createHint(bonus: Double) =
    val random = (Random.nextDouble * 100) - bonus
    val progression = items.now().filter(_.progression)
    val useful = items.now().filter(_.useful)
    val filler = items.now().filter(_.filler)
    val trap = items.now().filter(_.trap)
    val pool =
      if random < 10 && progression.nonEmpty then progression
      else if random < 30 && useful.nonEmpty then useful
      else if filler.nonEmpty then filler
      else trap

    Random.shuffle(pool).headOption.map { item =>
      client.hint(List(item.locationId), HintStatus.unspecified)
      items.update(_.filter(_.locationId != item.locationId))
      span(
        if item.progression then span("This should help you progress:")
        else if item.useful then span("This should be useful:")
        else span("This might not be worth your time:"),
        p(
          span(
            className := "color-player",
            item.sender.name
          ),
          " will find ",
          span(
            className := "color-player",
            item.receiver.name
          ),
          "'s ",
          span(
            className:= "color-item " + (if item.progression || item.useful then "useful" else if item.filler then "filler" else "trap"),
            item.name
          ),
          " in ",
          span(
            className := "color-locaction",
            item.locationName
          ),
          "!")
      )
    }

  def resultScreen(text: String, giveHint: Boolean, bonus: Double) =
    val loadingVar = Var(false)
    val hint = if giveHint then createHint(bonus) else None
    div(
      h2(text),
      hint.getOrElse(
        if giveHint then p("Seems like you got unlucky this time, no hint for you 😞")
        else p("You'll do better next time!")
      ),
      child <-- loadingVar.signal.map { loading =>
        if !loading then
          div(
            className := "actions",
            button(
              typ := "button",
              "New Puzzle",
              onClick --> { _ =>
                loadingVar.set(true)
                await(getNewPuzzle().map { puzzle =>
                  result.emit(None)
                  puzzle
                }, silent = true)
              }
            ),
            button(
              typ := "button",
              "Disconnect",
              onClick --> { _ =>
                expectedDiscconnect = true
                client.socket.disconnect()
                Router.push(Connect())
              }
            )
          )
        else Loader(".5em")
      }
    )

  def start =
    val p = Promise[Unit]()
    dom.window.setTimeout(() => p.success(()), 0)
    p.future.flatMap(_ => getNewPuzzle())

  def updateElo(solved: Boolean, puzzleRating: Int) =
    val probability = (1d / (1d + Math.pow(10, ((puzzleRating - playerElo) / 400d))))
    val result = if solved then 1 else 0
    playerElo = Math.round(playerElo + (50 * (result - probability))).toInt
    dom.window.localStorage.setItem("playersPuzzleElo", playerElo.toString)

  def ready(puzzle: ChessPuzzle) =
    div(
      position := "relative",
      ChessPuzzleComponent(
        puzzle,
        allowHints = true,
        initialLives = 3,
        availableHints = items.signal.map(_.length),
        resultBus = result.writer
      ),
      child.maybe <-- result.events.map(result =>
        result.foreach(res => updateElo(res.solved, puzzle.rating))
        result.map {
          case ChessPuzzle.Result(solved = true, usedHints = false, hadErrors = false) => Overlay(OverlayType.full, resultScreen("Perfect Solution!", true, 5))
          case ChessPuzzle.Result(solved = true, usedHints = false, hadErrors = true) => Overlay(OverlayType.full, resultScreen("Well done!", true, 2.5))
          case ChessPuzzle.Result(solved = true, usedHints = true, hadErrors = _) => Overlay(OverlayType.full, resultScreen("Nice!", true, 2.5))
          case ChessPuzzle.Result(solved = false, usedHints = _, hadErrors = _) => Overlay(OverlayType.full, resultScreen("Try again!", false, 0))
        }
      )
    )

// val examplePuzzle =
//   ChessPuzzle(
//     "000aY",
//     1430,
//     "g5e7 a5c3 b2c3 c6e7".split(" ").toVector,
//     "r4rk1/pp3ppp/2n1b3/q1pp2B1/8/P1Q2NP1/1PP1PP1P/2KR3R w - - 0 15",
//     "b",
//     "advantage master middlegame short".split(" ").toVector
//   )
// val exampleMultipleSolutions = 
//   ChessPuzzle(
//     "001KR",
//     591,
//     "h8g8 f1f8".split(" ").toVector,
//     "6Qk/p1p3pp/4N3/1p6/2q1r1n1/2B5/PP4PP/3R1R1K b - - 0 28",
//     "w",
//     "mate mateIn1 middlegame oneMove".split(" ").toVector
//   )
// val exampleWithPromotion =
//   ChessPuzzle(
//     "OqRo9",
//     1231,
//     "d3f3 g4f3 g2f3 b4a3 d6b5 a3a2 b5c3 a2a1q".split(" ").toVector,
//     "6k1/7p/3N2p1/8/1p4pP/P1bR1rP1/2P2PK1/8 w - - 0 37",
//     "b",
//     "advancedPawn crushing endgame promotion veryLong".split(" ").toVector
//   )
