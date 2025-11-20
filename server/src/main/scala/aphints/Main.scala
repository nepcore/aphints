package aphints

import cats.effect.{IO, IOApp}
import fs2.io.file.{Files, Path}
import io.circe.parser.decode
import aphints.models.ServerConfig
import skunk.Session
import natchez.Trace.Implicits.noop

object Main extends IOApp.Simple:
  val run =
    Files[IO]
      .readUtf8(Path("config.json").absolute)
      .map(decode[ServerConfig])
      .compile
      .onlyOrError
      .flatMap {
        case Left(err) => IO.raiseError(err)
        case Right(config) =>
          Session.pooled[IO](
            host = config.dbHost,
            port = config.dbPort,
            user = config.dbUser,
            database = config.dbName,
            password = config.dbPass,
            max = 10
          ).use { dbPool =>
            Server.run[IO](config, dbPool)
          }
      }
