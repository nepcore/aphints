package aphints.facades.archipelagoJs

import scala.scalajs.js
import scala.scalajs.js.annotation.*
import scala.scalajs.js.JSConverters.*
import scala.concurrent.{Future, ExecutionContext}

trait Events[A] extends js.Object:
  def on[E <: A](event: String, listener: js.Function1[E, Unit]): Events[A]

object Events:
  extension (se: Events[SocketEvent])
    def disconnect(): Unit = se.asInstanceOf[js.Dynamic].applyDynamic("disconnect")()
    def send(packets: SocketEvent*) =
      se.asInstanceOf[js.Dynamic].applyDynamic("send")(packets*)
      se

trait SocketEvent extends js.Object:
  val cmd: String

object SocketEvent:
  class Connected(
    val cmd: String,
    val team: Int,
    val slot: Int,
    val players: js.Array[NetworkPlayer],
    val missing_locations: js.Array[Int],
    val checked_locations: js.Array[Int],
    val slot_data: js.Any,
    val slot_info: js.Dictionary[NetworkSlot],
    val hint_points: Int
  ) extends SocketEvent
  class ReceivedItems(
    val cmd: String,
    val index: Int,
    val items: js.Array[NetworkItem]
  ) extends SocketEvent

trait ItemEvent extends js.Object
object ItemEvent:
  class ItemsReceived() extends ItemEvent
  class HintsInitialized() extends ItemEvent
  class Hint(
    val entrance: String,
    val found: Boolean,
    val item: Item
  ) extends ItemEvent
  extension (hi: HintsInitialized)
    def hints: List[Hint] = hi.asInstanceOf[js.Array[Hint]].toList
  extension (ir: ItemsReceived)
    def items: List[Item] = ir.asInstanceOf[js.Array[Item]].toList

object HintStatus:
  val unspecified = 0
  val noPriority = 10
  val avoid = 20
  val priority = 30
  val found = 40

class NetworkItem(
  val item: Int,
  val location: Int,
  val player: Int,
  val flags: Int
) extends js.Object

class NetworkPlayer(
  val alias: String,
  val name: String,
  val slot: Int,
  val team: Int
) extends js.Object

class NetworkSlot(
  val game: String,
  val name: String,
  val `type`: Int,
  val group_members: js.Array[Int]
) extends js.Object

class Player(
  val name: String,
  val alias: String,
  val game: String,
  val `type`: Int,
  val team: Int,
  val slot: Int,
  val members: js.Array[Player],
  val groups: js.Array[Player]
) extends js.Object

class Item(
  val receiver: Player,
  val sender: Player,
  val name: String,
  val id: Int,
  val locationName: String,
  val locationId: Int,
  val locationGame: String,
  val progression: Boolean,
  val useful: Boolean,
  val trap: Boolean,
  val filler: Boolean,
  val flags: Boolean
) extends js.Object

@js.native @JSImport("archipelago.js", "Client")
private[archipelagoJs] class InternalAPClient(options: APClientOptions) extends js.Object:
  val socket: Events[SocketEvent] = js.native
  val items: Events[ItemEvent] = js.native
  def login(url: String, name: String, game: String, options: js.UndefOr[ConnectionOptions]): js.Promise[js.UndefOr[js.Object]] = js.native
  def scout(locations: js.Array[Int], createHint: Int): js.Promise[js.Array[Item]] = js.native

final case class APClient(options: APClientOptions = APClientOptions()):
  private val internal = new InternalAPClient(options)
  def socket = internal.socket
  def items = internal.items
  def login(url: String, name: String, game: String = "", options: Option[ConnectionOptions] = None)(using ExecutionContext): Future[Option[Map[String, js.Any]]] =
    internal.login(url, name, game, options.orUndefined).toFuture.map { maybeSlotData =>
      maybeSlotData.toOption.map(_.asInstanceOf[js.Dictionary[js.Any]].toMap)
    }
  def scout(locations: List[Int], createHint: Int = 0)(using ExecutionContext): Future[List[Item]] =
    internal.scout(locations.toJSArray, createHint).toFuture.map(_.toList)
  def hint(l: List[Int], s: Int) =
    socket.send(new SocketEvent {
      val cmd = "CreateHints"
      val locations = l.toJSArray
      val status = s
    })

class APClientOptions(
  val timeout: Int = 10000,
  val autoFetchDataPackage: Boolean = true,
  val maximumMessages: Int = 1000,
  val debugLogVersions: Boolean = true
) extends js.Object

class APVersion(
  val major: Int,
  val minor: Int,
  val build: Int
) extends js.Object

type ItemHandling = Int
@js.native @JSImport("archipelago.js", "itemsHandlingFlags")
object ItemHandling extends js.Object:
  def minimal: ItemHandling = js.native
  def others: ItemHandling = js.native
  def own: ItemHandling = js.native
  def starting: ItemHandling = js.native
  def all: ItemHandling = js.native

class ConnectionOptions(
  val password: String = "",
  val tags: js.Array[String] = List.empty.toJSArray,
  val version: APVersion = APVersion(0, 6, 3),
  val items: ItemHandling = ItemHandling.all,
  val slotData: Boolean = true
) extends js.Object
