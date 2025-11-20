package aphints

import com.raquo.laminar.api.L.{*, given}
import org.scalajs.dom
import aphints.views.{View, Connect}
import scala.concurrent.ExecutionContext.Implicits.global

object Router:
  private val view = Var[View](Connect())
  def push(next: View) = view.set(next)
  def render = div(
    child <-- view.signal.map { view =>
      dom.document.title = view.title
      view.render
    }
  )
