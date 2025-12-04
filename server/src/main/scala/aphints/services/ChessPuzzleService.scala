package aphints.services

import aphints.models.ChessPuzzle
import cats.effect.{Resource, MonadCancelThrow}
import cats.effect.std.Random
import cats.syntax.all.*
import skunk.Session

trait ChessPuzzleService[F[_]]:
  def randomPuzzle(): F[ChessPuzzle]
  def randomPuzzleWithRating(min: Int, max: Int): F[ChessPuzzle]

object ChessPuzzleService:
  def impl[F[_]: MonadCancelThrow: Random](dbPool: Resource[F, Session[F]]): ChessPuzzleService[F] = new:
    def randomPuzzle(): F[ChessPuzzle] =
      dbPool.use(ChessPuzzle.random(_))
    def randomPuzzleWithRating(min: Int, max: Int): F[ChessPuzzle] =
      dbPool.use(ChessPuzzle.randomByRating(_, min, max))
