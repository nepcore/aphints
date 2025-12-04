package aphints

import cats.effect.{Async, Resource}
import cats.effect.std.Random
import cats.syntax.all.*
import com.comcast.ip4s.*
import org.http4s.server.middleware.Logger
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.implicits.*
import fs2.io.file.Files
import fs2.io.net.Network
import skunk.Session
import aphints.models.ServerConfig
import aphints.services.ChessPuzzleService
import aphints.routes.ChessPuzzleRoutes

object Server:
  def run[F[_]: Async: Random: Files: Network](config: ServerConfig, dbPool: Resource[F, Session[F]]) =
    val chessPuzzleService = ChessPuzzleService.impl[F](dbPool)
    val chessPuzzleRoutes = ChessPuzzleRoutes[F](chessPuzzleService)
    val app = Logger.httpApp(true, true)(
        chessPuzzleRoutes.orNotFound
      )
    for
      _ <- EmberServerBuilder.default[F]
        .withHost(ipv4"0.0.0.0")
        .withPort(port"8083")
        .withHttpApp(app)
        .build
        .useForever
    yield ()
