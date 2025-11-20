package aphints.fetch

import io.circe.{Decoder, Encoder, Json}
import io.circe.parser
import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.js.TypeError
import org.typelevel.ci.CIString

enum Method(val js: org.scalajs.dom.HttpMethod):
  case GET extends Method(org.scalajs.dom.HttpMethod.GET)
  case POST extends Method(org.scalajs.dom.HttpMethod.POST)
  case DELETE extends Method(org.scalajs.dom.HttpMethod.DELETE)

trait RequestEncoder[A]:
  def encode(a: A): String

trait BaseEncoders:
  given RequestEncoder[Unit] = new:
    def encode(a: Unit): String = ""
  given optionEncoder[A](using enc: RequestEncoder[A]): RequestEncoder[Option[A]] = new:
    def encode(a: Option[A]): String = a.map(enc.encode).getOrElse("")
  given RequestEncoder[Json] = new:
    def encode(a: Json): String = a.toString
  given jsonEncoder[A](using enc: Encoder[A]): RequestEncoder[A] = new:
    def encode(a: A): String = enc(a).toString

trait ResponseDecoder[A]:
  def decode(s: String): Either[Throwable, A]

trait BaseDecoders:
  given ResponseDecoder[Unit] = new:
    def decode(s: String): Either[Throwable, Unit] = Right(())
  given jsonDecoder[A](using dec: Decoder[A]): ResponseDecoder[A] = new:
    def decode(s: String): Either[Throwable, A] =
      parser.decode[A](s)

case class Request[A](
  method: Method,
  url: String,
  body: Option[A],
  headers: Map[CIString, String]
)(
  using enc: Encoder[A]
) { self =>
  def toFetch =
    org.scalajs.dom.Request(
      url,
      new org.scalajs.dom.RequestInit { r =>
        r.method = self.method.js
        r.headers = {
          val h = new org.scalajs.dom.Headers {}
          self.headers.foreach((key, value) => h.append(key.toString, value))
          h
        }
        r.credentials = org.scalajs.dom.RequestCredentials.include
        if self.method != Method.GET then
          r.body = self.body.map(enc.apply(_).noSpaces).getOrElse(scala.scalajs.js.undefined)
      }
    )
}

object Request extends BaseEncoders:
  def apply(
    method: Method,
    url: String
  ) =
    new Request[Unit](method, url, None, Map.empty)

  def apply(
    method: Method,
    url: String,
    headers: Map[CIString, String]
  ) =
    new Request[Unit](method, url, None, headers)

  def apply[A](
    method: Method,
    url: String,
    body: A,
    headers: Map[CIString, String] = Map.empty
  )(using Encoder[A]) =
    new Request[A](method, url, Some(body), headers)

final case class Response[A](status: Int, headers: Map[CIString, String], body: A)
final case class ErrorResponse(res: org.scalajs.dom.Response, cause: Throwable)

final case class UnexpectedResponseCode(status: Int) extends Exception(s"unexpected response code: $status")

object FetchClient extends BaseEncoders with BaseDecoders:
  def run[A](request: Request[?])(using Decoder[A], ExecutionContext): Future[Either[ErrorResponse, Response[A]]] =
    org.scalajs.dom.window.fetch(request.toFetch).toFuture.flatMap { res =>
      if res.ok then
        res.text().toFuture
          .map(parser.decode)
          .flatMap {
            case Left(err) =>
              println(s"${request.url} failed decoding: ${err.getMessage}")
              Future.successful(Left(ErrorResponse(res, err)))
            case Right(decoded) => Future.successful(
              Right(Response(
                res.status,
                res.headers.flatMap {
                  case h if h.length > 1 => Some(CIString(h(0)) -> h(1))
                  case _ => None
                }.toMap,
                decoded
              ))
            )
          }
      else
        println(s"${request.url} failed with status ${res.status}")
        Future.successful(Left(ErrorResponse(res, UnexpectedResponseCode(res.status))))
    }.recoverWith {
      case err =>
        println(s"${request.url} caused exception ${err.getClass.getSimpleName}: ${err.getMessage}")
        org.scalajs.dom.console.error(err)
        Future.failed(err)
    }

  def expectR[A](request: Request[?])(using Decoder[A], ExecutionContext): Future[Response[A]] =
    run[A](request).flatMap(_.fold(
      err => Future.failed(err.cause),
      Future.successful
    ))

  def expect[A](request: Request[?])(using Decoder[A], ExecutionContext): Future[A] = expectR(request).map(_.body)
