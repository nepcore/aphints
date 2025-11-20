package aphints.models

import io.circe.Decoder

case class ServerConfig(
  dbHost: String,
  dbPort: Int,
  dbUser: String,
  dbPass: Option[String],
  dbName: String
)

object ServerConfig:
  given Decoder[ServerConfig] = Decoder.derived[ServerConfig]
