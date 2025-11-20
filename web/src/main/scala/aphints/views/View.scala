package aphints.views

import com.raquo.laminar.api.L.{*, given}
import scala.concurrent.{Future, ExecutionContext}
import scala.util.{Try, Failure, Success}
import aphints.components.Loader

trait View:
  def title: String
  def render: Element

trait ViewF[A](using ExecutionContext) extends View:
  private val suspended = Var[Try[Option[A]]](Success(None))
  final def await(future: Future[A], silent: Boolean = false) =
    suspended.set(Success(None))
    future
      .map { a => suspended.set(Success(Some(a))) }
      .failed.map { err => suspended.set(Failure(err)) }
  def notReady: Element = Loader()
  def ready(data: A): Element
  def failed: PartialFunction[Throwable, Element] = PartialFunction.empty
  private def unhandledError: PartialFunction[Throwable, Element] = {
    case err =>
      val name = err.getClass().getName()
      val msg = err.getMessage()
      span(
        s"An unhandled error occurred: $name($msg)"
      )
  }
  def start: Future[A]
  await(start)
  final def render: Element =
    div(
      child <-- suspended.signal.map {
        case Failure(exception) => failed.orElse(unhandledError)(exception)
        case Success(Some(value)) => ready(value)
        case Success(None) => notReady
      }
    )
