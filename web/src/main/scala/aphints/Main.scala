package aphints

import org.scalajs.dom
import com.raquo.laminar.api.L.renderOnDomContentLoaded

@main
def Main(): Unit =
  renderOnDomContentLoaded(
    dom.document.getElementById("app"),
    Router.render
  )
