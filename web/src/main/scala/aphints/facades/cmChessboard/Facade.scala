package aphints.facades.cmChessboard

import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import scala.scalajs.js.annotation.*
import org.scalajs.dom
import org.scalajs.dom.Element
import scala.concurrent.Future

type Square = String
type Piece = String

final class InternalState(
  val moveInputProcess: js.Promise[js.Any]
) extends js.Object

@js.native @JSImport("cm-chessboard", "Chessboard")
private[cmChessboard] class InternalChessboard(el: Element, props: ChessboardOptions) extends js.Object:
  val state: InternalState = js.native
  // base api
  def setPiece(square: Square, piece: Piece, animated: Boolean): js.Promise[Unit] = js.native
  def movePiece(from: Square, to: Square, animated: Boolean): js.Promise[Unit] = js.native
  def setPosition(fen: FEN, animated: Boolean): js.Promise[Unit] = js.native
  def setOrientation(color: PieceColor, animated: Boolean): js.Promise[Unit] = js.native
  def getPiece(square: Square): Piece = js.native
  def getPosition(): FEN = js.native
  def getOrientation(): PieceColor = js.native
  def enableMoveInput(handler: js.Function1[js.Object, js.UndefOr[Boolean]], color: PieceColor = null): Unit = js.native
  def disableMoveInput(): Unit = js.native
  def isMoveInputEnabled(): Boolean = js.native
  def destroy(): Unit = js.native
  // arrows extension
  def addArrow(typ: ArrowType, from: Square, to: Square): Unit = js.native
  def removeArrows(typ: ArrowType | Unit, from: Square | Unit, to: Square | Unit): Unit = js.native
  // markers extension
  def addLegalMovesMarkers(moves: js.Array[Move]): Unit = js.native
  def removeLegalMovesMarkers(): Unit = js.native
  def addMarker(typ: MarkerType, square: Square): Unit = js.native
  def removeMarkers(typ: MarkerType | Unit, square: Square | Unit): Unit = js.native
  // promotion dialog extension
  def showPromotionDialog(square: Square, color: PieceColor, callback: js.Function1[PromotionDialogResult, Unit]): Unit = js.native
  def isPromotionDialogShown(): Boolean = js.native

private[cmChessboard] class Chessboard(el: Element, options: ChessboardOptions):
  private[cmChessboard] val jsBoard = new InternalChessboard(el, options)
  private val loadedExtensions = options.extensions.toList.map(_.`class`)

  def hasExtension(ext: ChessboardExtensionClass): Boolean = loadedExtensions.contains(ext)

  def setPiece(square: Square, piece: Piece, animated: Boolean = false): Future[Unit] = jsBoard.setPiece(square, piece, animated).toFuture
  def movePiece(from: Square, to: Square, animated: Boolean = false): Future[Unit] = jsBoard.movePiece(from, to, animated).toFuture
  def setPosition(fen: FEN, animated: Boolean = false): Future[Unit] = jsBoard.setPosition(fen, animated).toFuture
  def setOrientation(color: PieceColor, animated: Boolean = false): Future[Unit] = jsBoard.setOrientation(color, animated).toFuture
  def getPiece(square: Square): Piece = jsBoard.getPiece(square)
  def position: FEN = jsBoard.getPosition()
  def orientation: PieceColor = jsBoard.getOrientation()

  def enableMoveInput(color: PieceColor)(handler: MoveInputEvent => js.UndefOr[Boolean]): Unit = enableMoveInput(handler, color)
  def enableMoveInput(handler: MoveInputEvent => js.UndefOr[Boolean]): Unit = enableMoveInput(handler, null)
  def enableMoveInput(handler: MoveInputEvent => js.UndefOr[Boolean], color: PieceColor): Unit =
    val f: js.Object => js.UndefOr[Boolean] = { obj =>
      handler(obj.asInstanceOf[MoveInputEvent])
    }
    jsBoard.enableMoveInput(f, color)

  def disableMoveInput(): Unit = jsBoard.disableMoveInput()
  def isMoveInputEnabled: Boolean = jsBoard.isMoveInputEnabled()

  def onMoveInputComplete(handler: Any => Any | js.Thenable[Any]): Unit =
    jsBoard.state.moveInputProcess.`then`(handler)

object Chessboard:
  @js.native @JSImport("cm-chessboard/assets/chessboard.css", "importStyle")
  private def importCSS(): Unit = js.native
  importCSS()
  @js.native @JSImport("cm-chessboard/assets/extensions/arrows/arrows.css", "importStyle")
  private def importArrowsCSS(): Unit = js.native
  importArrowsCSS()
  @js.native @JSImport("cm-chessboard/assets/extensions/markers/markers.css", "importStyle")
  private def importMarkersCSS(): Unit = js.native
  importMarkersCSS()
  @js.native @JSImport("cm-chessboard/assets/extensions/promotion-dialog/promotion-dialog.css", "importStyle")
  private def importPromotionCSS(): Unit = js.native
  importPromotionCSS()

  def apply(el: Element, options: ChessboardOptions = ChessboardOptions()) =
    new Chessboard(el, options)

final class MoveInputEvent(
  val `type`: InputEventType,
  val squareTo: Square,
  val squareFrom: Square,
  val piece: Piece,
  val promotion: String | Unit,
  val legalMove: Boolean | Unit
) extends js.Object

type FEN = String
@js.native @JSImport("cm-chessboard", "FEN")
object FEN extends js.Object:
  def empty: FEN = js.native
  def start: FEN = js.native

type PieceColor = String
@js.native @JSImport("cm-chessboard", "COLOR")
object PieceColor extends js.Object:
  def white: PieceColor = js.native
  def black: PieceColor = js.native

type BorderType = String
@js.native @JSImport("cm-chessboard", "BORDER_TYPE")
object BorderType extends js.Object:
  def none: BorderType = js.native
  def thin: BorderType = js.native
  def frame: BorderType = js.native

type InputEventType = String
@js.native @JSImport("cm-chessboard", "INPUT_EVENT_TYPE")
object InputEventType extends js.Object:
  def moveInputStarted: InputEventType = js.native
  def movingOverSquare: InputEventType = js.native
  def validateMoveInput: InputEventType = js.native
  def moveInputCanceled: InputEventType = js.native
  def moveInputFinished: InputEventType = js.native

final class Move(
  val from: Square,
  val to: Square,
  val promotion: String | Unit
) extends js.Object

extension (m: Move)
  def tuple: (Square, Square, String | Unit) = (m.from, m.to, m.promotion)

object Move:
  def apply(from: Square, to: Square, promotion: String | Unit): Move = new Move(from, to, promotion)

final class ChessboardOptions(
  val position: FEN = FEN.empty,
  val orientation: PieceColor = PieceColor.white,
  val responsive: Boolean = true,
  val assetsUrl: String = "./cm-chessboard/",
  val assetsCache: Boolean = true,
  val style: ChessboardStyle = ChessboardStyle(),
  val extensions: js.Array[ChessboardExtension] = js.Array()
) extends js.Object

final class ChessboardStyle(
  val cssClass: String = "default",
  val showCoordinates: Boolean = true,
  val borderType: BorderType = BorderType.none,
  val aspectRatio: Double = 1,
  val pieces: ChessboardPieces = ChessboardPieces(),
  val animationDuration: Double = 300
) extends js.Object

@js.native @JSImport("cm-chessboard/assets/pieces/standard.svg?no-inline", JSImport.Default)
val standardPieces: String = js.native
@js.native @JSImport("cm-chessboard/assets/pieces/staunty.svg?no-inline", JSImport.Default)
val stauntyPieces: String = js.native

object PieceSprites:
  def standard = standardPieces
  def staunty = stauntyPieces
  def alfarishy = "/pieces/alfarishy.svg"
  def alpha = "/pieces/alpha.svg"
  def ansuz = "/pieces/ansuz.svg"
  def caliente = "/pieces/caliente.svg"
  def cardinal = "/pieces/cardinal.svg"
  def libra = "/pieces/libra.svg"
  def xkcd = "/pieces/xkcd.svg"

final class ChessboardPieces(
  val tileSize: Double = 40,
  val file: String = PieceSprites.standard
) extends js.Object

final class ChessboardExtension(
  val `class`: ChessboardExtensionClass,
  val props: js.Object = null
) extends js.Object

trait ChessboardExtensionClass extends js.Object

@js.native @JSImport("cm-chessboard/src/extensions/arrows/Arrows.js", "Arrows")
object Arrows extends ChessboardExtensionClass

@js.native @JSImport("cm-chessboard/assets/extensions/arrows/arrows.svg?no-inline", JSImport.Default)
val arrows: String = js.native

final class ArrowsOptions(
  val sprite: String = arrows,
  val slice: String = "arrowDefault",
  val headSize: Double = 7,
  val offsetFrom: Double = 0,
  val offsetTo: Double = 0.55
) extends js.Object

trait ArrowType extends js.Object:
  def `class`: String
@js.native @JSImport("cm-chessboard/src/extensions/arrows/Arrows.js", "ARROW_TYPE")
object ArrowType extends js.Object:
  def default: ArrowType = js.native
  def success: ArrowType = js.native
  def info: ArrowType = js.native
  def warning: ArrowType = js.native
  def danger: ArrowType = js.native

object ArrowExtension:
  extension (c: Chessboard)
    def addArrow(typ: ArrowType, from: Square, to: Square) = c.jsBoard.addArrow(typ, from, to)
    def removeArrow(typ: ArrowType, from: Square, to: Square) = c.jsBoard.removeArrows(typ, from, to)
    def removeArrowsByType(typ: ArrowType) = c.jsBoard.removeArrows(typ, (), ())
    def removeArrowsByFrom(from: Square) = c.jsBoard.removeArrows((), from, ())
    def removeArrowsByTo(to: Square) = c.jsBoard.removeArrows((), (), to)

@js.native @JSImport("cm-chessboard/src/extensions/markers/Markers.js", "Markers")
object Markers extends ChessboardExtensionClass

@js.native @JSImport("cm-chessboard/assets/extensions/markers/markers.svg?no-inline", JSImport.Default)
val markers: String = js.native

final class MarkersOptions(
  val autoMarkers: MarkerType = MarkerType.frame,
  val sprite: String = markers
) extends js.Object

trait MarkerType extends js.Object:
  def `class`: String
  def slice: String
  def position: String | Unit
@js.native @JSImport("cm-chessboard/src/extensions/markers/Markers.js", "MARKER_TYPE")
object MarkerType extends js.Object:
  def frame: MarkerType = js.native
  def framePrimary: MarkerType = js.native
  def frameDanger: MarkerType = js.native
  def circle: MarkerType = js.native
  def circlePrimary: MarkerType = js.native
  def circleDanger: MarkerType = js.native
  def circleDangerFilled: MarkerType = js.native
  def square: MarkerType = js.native
  def dot: MarkerType = js.native
  def bevel: MarkerType = js.native
object CustomMarkerType:
  val squarePrimary: MarkerType = new MarkerType {
    val `class` = "marker-square-primary"
    val slice = "markerSquare"
    val position = ()
  }
  val squareDanger: MarkerType = new MarkerType {
    val `class` = "marker-square-danger"
    val slice = "markerSquare"
    val position = ()
  }

object MarkerExtension:
  extension (c: Chessboard)
    def addLegalMovesMarkers(moves: List[Move]): Unit = c.jsBoard.addLegalMovesMarkers(moves.toJSArray)
    def removeLegalMovesMarkers(): Unit = c.jsBoard.removeLegalMovesMarkers()
    def addMarker(typ: MarkerType, square: Square): Unit = c.jsBoard.addMarker(typ, square)
    def removeMarker(typ: MarkerType, square: Square): Unit = c.jsBoard.removeMarkers(typ, square)
    def removeMarkersByType(typ: MarkerType): Unit = c.jsBoard.removeMarkers(typ, ())
    def removeMarkersBySquare(square: Square): Unit = c.jsBoard.removeMarkers((), square)

@js.native @JSImport("cm-chessboard/src/extensions/promotion-dialog/PromotionDialog.js", "PromotionDialog")
object PromotionDialog extends ChessboardExtensionClass

type PromotionDialogResultType = String
@js.native @JSImport("cm-chessboard/src/extensions/promotion-dialog/PromotionDialog.js", "PROMOTION_DIALOG_RESULT_TYPE")
object PromotionDialogResultType extends js.Object:
  def pieceSelected: PromotionDialogResultType = js.native
  def canceled: PromotionDialogResultType = js.native

final class PromotionDialogResult(
  val `type`: PromotionDialogResultType,
  val square: Square,
  val piece: String
) extends js.Object

object PromotionDialogExtension:
  extension (c: Chessboard)
    def showPromotionDialog(square: Square, color: PieceColor)(callback: PromotionDialogResult => Unit): Unit = c.jsBoard.showPromotionDialog(square, color, callback)
    def isPromotionDialogShown(): Boolean = c.jsBoard.isPromotionDialogShown()

@js.native @JSImport("cm-chessboard/src/extensions/right-click-annotator/RightClickAnnotator.js", "RightClickAnnotator")
object RightClickAnnotator extends ChessboardExtensionClass
