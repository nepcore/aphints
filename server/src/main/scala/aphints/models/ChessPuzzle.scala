package aphints.models

import io.circe.{Encoder, Json}
import org.http4s.EntityEncoder
import org.http4s.circe.*
import skunk.{Decoder, Session}
import skunk.codec.all.*
import skunk.implicits.*
import cats.effect.std.Random
import cats.MonadThrow
import cats.syntax.all.*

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
  val playerColor: PlayerColor,
  val rating: Int
)

object ChessPuzzle:
  given Encoder[ChessPuzzle] = Encoder.derived[ChessPuzzle]
  given ee[F[_]]: EntityEncoder[F, ChessPuzzle] = jsonEncoderOf[F, ChessPuzzle]

  private val decoder: Decoder[ChessPuzzle] = (varchar(10) *: text *: varchar(100) *: int4).map { (id, moves, fen, rating) =>
    ChessPuzzle(
      id,
      moves.split(" ").toVector,
      fen,
      PlayerColor.currentFromFEN(fen).invert,
      rating
    )
  }

  private val selectChessPuzzles = sql"""select id, moves, fen, rating from chess_puzzles"""

  private val randomQuery = sql"""
    $selectChessPuzzles tablesample system (0.5) order by random() limit 1
  """.query(decoder)
  def random[F[_]](db: Session[F]): F[ChessPuzzle] =
    db.unique(randomQuery)

  private val randomByRatingQuery = sql"""
    $selectChessPuzzles where rating > $int4 and rating < $int4 order by random() limit 1
  """.query(decoder)
  def randomByRating[F[_]](db: Session[F], min: Int, max: Int): F[ChessPuzzle] =
    db.unique(randomByRatingQuery)(min, max)
