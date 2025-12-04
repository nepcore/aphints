package aphints.routes

import cats.effect.Sync
import cats.implicits.*
import org.http4s.HttpRoutes
import org.http4s.dsl.Http4sDsl
import aphints.services.ChessPuzzleService

object ChessPuzzleRoutes:
  def apply[F[_]: Sync](svc: ChessPuzzleService[F]): HttpRoutes[F] =
    val dsl = new Http4sDsl[F]{}
    import dsl._
    HttpRoutes.of[F]:
      case GET -> Root / "api" / "chessPuzzle" / "random" =>
        for
          puzzle <- svc.randomPuzzle().adaptErr { err =>
            println(s"error: ${err.getMessage()}: ${err.getCause()}")
            err.printStackTrace()
            err
          }
          res <- Ok(puzzle)
        yield res
      case GET -> Root / "api" / "chessPuzzle" / "randomWithRating" / IntVar(min) / IntVar(max) =>
        for
          puzzle <- svc.randomPuzzleWithRating(min, max).adaptErr { err =>
            println(s"error: ${err.getMessage()}: ${err.getCause()}")
            err.printStackTrace()
            err
          }
          res <- Ok(puzzle)
        yield res
