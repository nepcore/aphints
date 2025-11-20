package aphints.services

import aphints.models.ChessPuzzle
import cats.effect.{Resource, MonadCancelThrow}
import cats.effect.std.Random
import cats.syntax.all.*
import skunk.Session

trait ChessPuzzleService[F[_]]:
  def randomPuzzle(): F[Option[ChessPuzzle]]

object ChessPuzzleService:
  def impl[F[_]: MonadCancelThrow: Random](dbPool: Resource[F, Session[F]]): F[ChessPuzzleService[F]] = dbPool.use(ChessPuzzle.count).map { puzzleCount =>
    new:
      def randomPuzzle(): F[Option[ChessPuzzle]] = dbPool.use(randomPuzzle(_))
      private def randomPuzzle(db: Session[F], attempt: Int = 1): F[Option[ChessPuzzle]] =
        Random[F]
          .nextLongBounded(puzzleCount)
          // random is 0 based, postgres ids start at 1
          .map(_ + 1)
          .flatMap { id =>
            ChessPuzzle.getByAutoId(db, id).flatMap {
              case None if attempt > 10 => MonadCancelThrow[F].pure(None)
              case None => randomPuzzle(db, attempt + 1)
              case p => MonadCancelThrow[F].pure(p)
            }
          }
  }
