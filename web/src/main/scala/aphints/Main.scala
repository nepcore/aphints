package aphints

import org.scalajs.dom
import com.raquo.laminar.api.L.renderOnDomContentLoaded

@main
def Main(): Unit =
  applyColorScheme()
  renderOnDomContentLoaded(
    dom.document.getElementById("app"),
    Router.render
  )

def applyColorScheme(): Unit =
  Option(dom.window.localStorage.getItem("colorScheme")).collect {
    case "dark" =>
      dom.document.body.classList.remove("light")
      dom.document.body.classList.add("dark")
    case "light" =>
      dom.document.body.classList.remove("dark")
      dom.document.body.classList.add("light")
    case "auto" =>
      dom.document.body.classList.remove("dark")
      dom.document.body.classList.remove("light")
  }
