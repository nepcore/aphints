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
      child.maybe <-- connecting.signal.map { connecting =>
        Option.when(connecting)(Overlay(OverlayType.full, Loader()))
      }
    )
