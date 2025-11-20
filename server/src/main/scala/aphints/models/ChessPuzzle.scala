package aphints.models

import io.circe.{Encoder, Json}
import org.http4s.EntityEncoder
import org.http4s.circe.*
import skunk.Session
import skunk.codec.all.*
import skunk.implicits.*

sealed trait PlayerColor:
  def invert: PlayerColor
object PlayerColor:
  case object White extends PlayerColor:
    def invert: PlayerColor = Black
    override def toString = "w"
  case object Black extends PlayerColor:
    def invert: PlayerColor = White
    override def toString = "b"
  def currentFromFEN(fen: String) =
    if fen.split(" ")(1) == "w" then White else Black

  given Encoder[PlayerColor] = pc =>
    Json.fromString(pc.toString)

final case class ChessPuzzle(
  val id: String,
  val moves: Vector[String],
  val initialPosition: String,
  val playerColor: PlayerColor
)

object ChessPuzzle:
  given Encoder[ChessPuzzle] = Encoder.derived[ChessPuzzle]
  given ee[F[_]]: EntityEncoder[F, ChessPuzzle] = jsonEncoderOf[F, ChessPuzzle]

  private val getByAutoIdQuery = sql"""
    select id, moves, fen from chess_puzzles where auto_id = $int8
  """.query(varchar(10) *: text *: varchar(100)).map { (id, moves, fen) =>
    ChessPuzzle(
      id,
      moves.split(" ").toVector,
      fen,
      PlayerColor.currentFromFEN(fen).invert
    )
  }
  def getByAutoId[F[_]](db: Session[F], id: Long): F[Option[ChessPuzzle]] =
    db.option(getByAutoIdQuery)(id)

  private val countQuery = sql"""select count(1) from chess_puzzles""".query(int8)
  def count[F[_]](db: Session[F]): F[Long] = db.unique(countQuery)
