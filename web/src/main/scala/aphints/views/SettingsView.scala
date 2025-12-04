package aphints.views

import com.raquo.laminar.api.L.{*, given}
import com.raquo.airstream.web.WebStorageVar
import aphints.Router
import aphints.components.Board

case class SettingsView(prev: View) extends View:
  def title = "Settings"
  def render =
    val colorScheme = WebStorageVar.localStorage("colorScheme", None).text("auto")
    val boardStyle = WebStorageVar.localStorage("boardStyle", None).text("default")
    val border = WebStorageVar.localStorage("border", None).text("none")
    val showCoordinates = WebStorageVar.localStorage("showCoordinates", None).bool(true)
    val pieces = WebStorageVar.localStorage("pieces", None).text("standard")
    val boardUpdate = Var(0)
    def rerenderBoard() = boardUpdate.update(_ + 1)
    div(
      className := "settings",
      div(className := "board",
        child <-- boardUpdate.signal.map(_ => Board(EventBus().writer).render)
      ),
      div(
        className := "board-companion",
        gap := "1rem",
        label(
          "Dark/Light",
          display := "flex",
          span(flexGrow := 1),
          select(
            controlled(
              value <-- colorScheme,
              onChange.mapToValue --> { value =>
                colorScheme.set(value)
                aphints.applyColorScheme()
              }
            ),
            option("Browser default", value := "auto"),
            option("Dark", value := "dark"),
            option("Light", value := "light")
          )
        ),
        label(
          "Board",
          display := "flex",
          span(flexGrow := 1),
          select(
            controlled(
              value <-- boardStyle,
              onChange.mapToValue --> { value =>
                boardStyle.set(value)
                rerenderBoard()
              }
            ),
            option("Default", value := "default"),
            option("Green", value := "green"),
            option("Blue", value := "blue"),
            option("Black and White", value := "black-and-white")
          )
        ),
        label(
          "Show frame",
          display := "flex",
          span(flexGrow := 1),
          input(
            typ := "checkbox",
            controlled(
              checked <-- border.signal.map(_ == "frame"),
              onClick --> { _ =>
                border.update(curr => if curr == "frame" then "none" else "frame")
                rerenderBoard()
              }
            )
          )
        ),
        label(
          "Show coordinates",
          display := "flex",
          span(flexGrow := 1),
          input(
            typ := "checkbox",
            controlled(
              checked <-- showCoordinates,
              onClick --> { _ =>
                showCoordinates.update(!_)
                rerenderBoard()
              }
            )
          )
        ),
        label(
          "Pieces",
          display := "flex",
          span(flexGrow := 1),
          select(
            controlled(
              value <-- pieces,
              onChange.mapToValue --> { value =>
                pieces.set(value)
                rerenderBoard()
              }
            ),
            option("Standard", value := "standard"),
            option("Staunty", value := "staunty"),
            option("Alfarishy", value := "alfarishy"),
            option("Alpha", value := "alpha"),
            option("Ansuz", value := "ansuz"),
            option("Caliente", value := "caliente"),
            option("Cardinal", value := "cardinal"),
            option("Libra", value := "libra"),
            option("XKCD", value := "xkcd")
          )
        ),
        button(
          typ := "button",
          "Back",
          onClick --> { _ => Router.push(prev) }
        )
      )
    )
