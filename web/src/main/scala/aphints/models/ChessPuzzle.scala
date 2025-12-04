package aphints.models

import io.circe.{Json, Decoder}

final case class ChessPuzzle(
  val id: String,
  val moves: Vector[String],
  val initialPosition: String,
  val playerColor: String,
  val rating: Int
)

object ChessPuzzle:
  given Decoder[ChessPuzzle] = Decoder.derived[ChessPuzzle]

  final case class Result(
    solved: Boolean = false,
    usedHints: Boolean = false,
    hadErrors: Boolean = false
  )
