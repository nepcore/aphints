package aphints.views

import com.raquo.laminar.api.L.{*, given}
import com.raquo.airstream.web.WebStorageVar
import io.circe.Codec
import io.circe.syntax.*
import io.circe.parser.decode
import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import scala.concurrent.ExecutionContext
import aphints.Router
import aphints.components.{Overlay, OverlayType, Loader}
import aphints.facades.archipelagoJs.{APClient, ConnectionOptions, SocketEvent, ItemEvent}

case class Connection(
  val host: String,
  val port: Int,
  val slot: String,
  val pass: String
)

object Connection:
  given Codec[Connection] = Codec.derived[Connection]

final case class Connect()(using ExecutionContext) extends View:
  private val host = Var("archipelago.gg")
  private val port = Var("38281")
  private val slot = Var("")
  private val pass = Var("")
  private val connecting = Var(false)
  private val storedConnections = WebStorageVar.localStorage("remembered", None).withCodec[List[Connection]](
    _.asJson.toString,
    decode[List[Connection]](_).toTry,
    scala.util.Success(List.empty)
  )
  def title = "Connect to Archipelago"
  private def connect(conn: Connection) =
    connecting.update(_ => true)
    val client = APClient()
    client.login(
      s"${conn.host}:${conn.port}",
      conn.slot,
      options = Some(
        ConnectionOptions(
          password = conn.pass,
          tags = List("HintGame").toJSArray
        )
      )
    )
    client.socket.on[SocketEvent.Connected]("connected", { connected =>
      client.items.on[ItemEvent.HintsInitialized]("hintsInitialized", { hints =>
        storedConnections.update { conns =>
          if conns.exists(_ == conn) then conns.sortWith((a, _) => a == conn) else conn +: conns
        }
        val hinted = hints.hints.filterNot(_.found).map(_.item.locationId)
        client.scout(connected.missing_locations.toList).map { items =>
          val unhinted = items.filter(item => !hinted.contains(item.locationId))
          Router.push(ChessPuzzleView(client, unhinted))
        }
      })
    })
  def render =
    div(
      className := "connect",
      div(
        className := "form",
        h2("Connect to Archipelago"),
        span(
          className := "input-field",
          input(
            idAttr := "host",
            typ := "text",
            placeholder := "Host",
            controlled(
              value <-- host,
              onInput.mapToValue --> host
            )
          ),
          label(
            span("Host"),
            forId := "host"
          )
        ),
        span(
          className := "input-field",
          input(
            idAttr := "port",
            typ := "text",
            placeholder := "Port",
            controlled(
              value <-- port,
              onInput.mapToValue --> port
            )
          ),
          label(
            span("Port"),
            forId := "port"
          )
        ),
        span(
          className := "input-field",
          input(
            idAttr := "slot",
            typ := "text",
            placeholder := "Slot",
            controlled(
              value <-- slot,
              onInput.mapToValue --> slot
            )
          ),
          label(
            span("Slot"),
            forId := "slot"
          )
        ),
        span(
          className := "input-field",
          input(
            idAttr := "pass",
            typ := "text",
            placeholder := "Password",
            controlled(
              value <-- pass,
              onInput.mapToValue --> pass
            )
          ),
          label(
            span("Password"),
            forId := "pass"
          )
        ),
        button(
          typ := "button",
          "Connect",
          disabled <-- host.signal.combineWith(port.signal, slot.signal).map((host, port, slot) => host.isBlank() || slot.isBlank() || port.toIntOption.isEmpty),
          onClick --> { _ => connect(Connection(host.now(), port.now().toInt, slot.now(), pass.now())) }
        )
      ),
      div(
        className := "remembered",
        h2("Previous Connections"),
        children <-- storedConnections.signal.map { connections =>
          if connections.isEmpty then
            List(
              span(
                className := "remembered-empty-hint",
                "There's nothing here yet. Once you've connected to an Archipelago the connection details will appear here for easy reconnection."
              )
            )
          else
            connections.map { connection =>
              div(
                className := "remembered-connection",
                cursor := "pointer",
                span(
                  div(b(s"${connection.host}:${connection.port}")),
                  div(b("Slot: "), connection.slot)
                ),
                button(
                  typ := "button",
                  className := "icon",
                  svg.svg(
                    svg.viewBox := "0 0 448 512",
                    commentNode("Font Awesome Free v7.1.0 by @fontawesome - https://fontawesome.com License - https://fontawesome.com/license/free Copyright 2025 Fonticons, Inc."),
                    svg.path(
                      svg.d := "M136.7 5.9L128 32 32 32C14.3 32 0 46.3 0 64S14.3 96 32 96l384 0c17.7 0 32-14.3 32-32s-14.3-32-32-32l-96 0-8.7-26.1C306.9-7.2 294.7-16 280.9-16L167.1-16c-13.8 0-26 8.8-30.4 21.9zM416 144L32 144 53.1 467.1C54.7 492.4 75.7 512 101 512L347 512c25.3 0 46.3-19.6 47.9-44.9L416 144z",
                      svg.fill := "currentColor",
                    )
                  ),
                  onClick --> { ev => ev.preventDefault(); storedConnections.update(_.filter(_ != connection)) }
                ),
                onClick --> { _ => connect(connection) }
              )
            }
        }
      ),
      button(
        position := "absolute", top := "0", right := "0",
        typ := "button",
        className := "icon",
        svg.svg(
          svg.viewBox := "0 0 640 640",
          commentNode("Font Awesome Free v7.1.0 by @fontawesome - https://fontawesome.com License - https://fontawesome.com/license/free Copyright 2025 Fonticons, Inc."),
          svg.path(
            svg.d := "M259.1 73.5C262.1 58.7 275.2 48 290.4 48L350.2 48C365.4 48 378.5 58.7 381.5 73.5L396 143.5C410.1 149.5 423.3 157.2 435.3 166.3L503.1 143.8C517.5 139 533.3 145 540.9 158.2L570.8 210C578.4 223.2 575.7 239.8 564.3 249.9L511 297.3C511.9 304.7 512.3 312.3 512.3 320C512.3 327.7 511.8 335.3 511 342.7L564.4 390.2C575.8 400.3 578.4 417 570.9 430.1L541 481.9C533.4 495 517.6 501.1 503.2 496.3L435.4 473.8C423.3 482.9 410.1 490.5 396.1 496.6L381.7 566.5C378.6 581.4 365.5 592 350.4 592L290.6 592C275.4 592 262.3 581.3 259.3 566.5L244.9 496.6C230.8 490.6 217.7 482.9 205.6 473.8L137.5 496.3C123.1 501.1 107.3 495.1 99.7 481.9L69.8 430.1C62.2 416.9 64.9 400.3 76.3 390.2L129.7 342.7C128.8 335.3 128.4 327.7 128.4 320C128.4 312.3 128.9 304.7 129.7 297.3L76.3 249.8C64.9 239.7 62.3 223 69.8 209.9L99.7 158.1C107.3 144.9 123.1 138.9 137.5 143.7L205.3 166.2C217.4 157.1 230.6 149.5 244.6 143.4L259.1 73.5zM320.3 400C364.5 399.8 400.2 363.9 400 319.7C399.8 275.5 363.9 239.8 319.7 240C275.5 240.2 239.8 276.1 240 320.3C240.2 364.5 276.1 400.2 320.3 400z",
            svg.fill := "currentColor",
          )
        ),
        onClick --> { _ => Router.push(SettingsView(this)) }
      ),
      child.maybe <-- connecting.signal.map { connecting =>
        Option.when(connecting)(Overlay(OverlayType.full, Loader()))
      }
    )
